package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.library.Measure
import io.github.mohtasimijaz.routinefitness.data.library.MealKind
import io.github.mohtasimijaz.routinefitness.data.library.MealSlot
import io.github.mohtasimijaz.routinefitness.data.library.Venue
import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.HeightUnit
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import kotlin.math.abs

class PlanGeneratorTest {

    /** "Ali" from notes/plan-brain-6c.md. */
    private val ali = profile()

    // ------------------------------------------------------------ Calories

    @Test
    fun `calories match the worked example`() {
        val t = NutritionCalculator.targets(ali)
        assertEquals(1733, t.bmrKcal)
        assertEquals(2383, t.maintenanceKcal)
        assertEquals(1900, t.kcal)
        // Weight loss: 1.8 g/kg × 78.4 kg = 141 g.
        assertEquals(141, t.proteinG)
        assertEquals(59, t.fatG)
        assertEquals(201, t.carbsG)
    }

    @Test
    fun `calories never go below the safety floor`() {
        val smallWoman = profile(sex = Sex.Female, age = 60, heightCm = 150.0, weightKg = 45.0)
        assertEquals(NutritionCalculator.MIN_KCAL_WOMEN, NutritionCalculator.targets(smallWoman).kcal)
        val smallMan = profile(age = 18, heightCm = 150.0, weightKg = 45.0)
        assertEquals(NutritionCalculator.MIN_KCAL_MEN, NutritionCalculator.targets(smallMan).kcal)
    }

    @Test
    fun `goal and training days change the target`() {
        val build = NutritionCalculator.targets(profile(goal = Goal.BuildMuscle, days = 6))
        // 1733 × 1.725 × 1.10 = 3288 → 3300; protein 2.0 g/kg.
        assertEquals(3300, build.kcal)
        assertEquals(157, build.proteinG)
        // 1733 × 1.55 = 2686 → 2700.
        assertEquals(2700, NutritionCalculator.targets(profile(goal = Goal.StayFit, days = 4)).kcal)
    }

    @Test
    fun `protein is capped for people well above a healthy weight`() {
        val heavy = NutritionCalculator.targets(profile(weightKg = 140.0))
        // Weight at BMI 30 for 175 cm is about 91.9 kg → about 165 g, not 252 g.
        assertTrue(heavy.proteinG in 163..167)
        // Ali (BMI 25.6) is not affected: 1.8 × 78.4 = 141 g.
        assertEquals(141, NutritionCalculator.targets(ali).proteinG)
    }

    @Test
    fun `protein per kg follows the goal`() {
        assertEquals(1.8, NutritionCalculator.proteinPerKg(Goal.LoseWeight), 0.0)
        assertEquals(2.0, NutritionCalculator.proteinPerKg(Goal.BuildMuscle), 0.0)
        assertEquals(1.6, NutritionCalculator.proteinPerKg(Goal.StayFit), 0.0)
        // Stay fit: 1.6 × 78.4 = 125 g.
        assertEquals(125, NutritionCalculator.targets(profile(goal = Goal.StayFit)).proteinG)
    }

    @Test
    fun `protein never goes above 35 percent of calories`() {
        // A short, older woman at the 1,200 kcal floor: 1.8 g/kg would be 122 g (41% of calories).
        val small = NutritionCalculator.targets(profile(sex = Sex.Female, age = 70, heightCm = 150.0, weightKg = 68.0))
        assertEquals(NutritionCalculator.MIN_KCAL_WOMEN, small.kcal)
        assertEquals(105, small.proteinG) // 35% of 1,200 kcal ÷ 4
        // Across many people, protein stays within the range and every macro is positive.
        for (sex in Sex.entries) for (goal in Goal.entries) for (kg in listOf(40.0, 60.0, 90.0, 150.0)) {
            for (cm in listOf(145.0, 170.0, 200.0)) for (age in listOf(16, 40, 80)) {
                val t = NutritionCalculator.targets(profile(sex = sex, goal = goal, age = age, heightCm = cm, weightKg = kg))
                assertTrue("$sex $goal $kg $cm $age", t.proteinG * 4 <= t.kcal * NutritionCalculator.MAX_PROTEIN_SHARE + 2)
                assertTrue("$sex $goal $kg $cm $age", t.carbsG > 0 && t.fatG > 0)
            }
        }
    }

    // ------------------------------------------------------------ Splits and progression

    @Test
    fun `weekly splits follow the approved table`() {
        assertEquals(listOf(DayType.FullBodyA, DayType.FullBodyB, DayType.FullBodyC), splitFor(3))
        assertEquals(listOf(DayType.Upper, DayType.Lower, DayType.Upper, DayType.Lower), splitFor(4))
        assertEquals(listOf(DayType.Upper, DayType.Lower, DayType.Push, DayType.Pull, DayType.Legs), splitFor(5))
        assertEquals(listOf(DayType.Push, DayType.Pull, DayType.Legs, DayType.Push, DayType.Pull, DayType.Legs), splitFor(6))
    }

    @Test
    fun `recovery weeks fall every 4th week but not in short plans or the final week`() {
        fun recovery(weeks: Int) = (1..weeks).filter { Progression.isRecoveryWeek(it, weeks) }
        assertEquals(listOf(4, 8), recovery(12))
        assertEquals(listOf(4, 8, 12), recovery(13))
        assertEquals(emptyList<Int>(), recovery(3))
        assertEquals(emptyList<Int>(), recovery(4))
    }

    @Test
    fun `reps and sets build up week by week`() {
        val planner = WorkoutPlanner(ali, seed = 1)
        fun firstLift(week: Int) = planner.workout(trainingIndex = 0, week = week).main.first()
        assertEquals(listOf(10, 11, 12, 10), (1..4).map { firstLift(it).target })
        assertEquals(listOf(3, 3, 3, 2), (1..4).map { firstLift(it).sets })
        // Next block: one more set on big exercises.
        assertEquals(4, firstLift(5).sets)
    }

    // ------------------------------------------------------------ Workouts

    @Test
    fun `the worked example's first workout`() {
        val workout = WorkoutPlanner(ali, seed = PlanGenerator.stableSeed(ali)).workout(trainingIndex = 0, week = 1)
        assertEquals(DayType.FullBodyA, workout.dayType)
        assertEquals(5, workout.main.size)
        assertEquals(4, workout.warmUp.size)
        assertEquals(4, workout.stretches.size)
        val finisher = assertNotNullAndGet(workout.finisher)
        assertEquals(Measure.Minutes, finisher.exercise.measure)
        assertEquals(10, finisher.target)
        assertTrue(workout.estimatedMinutes in 35..60)
    }

    @Test
    fun `workouts only use exercises the user can do`() {
        val equipmentChoices = listOf(
            emptySet(), setOf(Equipment.Dumbbells), setOf(Equipment.ResistanceBand), setOf(Equipment.PullUpBar),
            Equipment.entries.toSet(),
        )
        for (level in Level.entries) for (place in TrainingPlace.entries) for (owned in equipmentChoices) for (days in 3..6) {
            val p = profile(level = level, place = place, equipment = owned, days = days, weeks = 9)
            val planner = WorkoutPlanner(p, seed = PlanGenerator.stableSeed(p))
            val expectedMain = when (level) {
                Level.Beginner -> 5
                Level.Intermediate -> 6
                Level.Advanced -> 7
            }
            for (week in listOf(1, 4, 5, 9)) for (index in 0 until days) {
                val workout = planner.workout(index, week)
                val where = "$level $place $owned $days days, week $week, day ${index + 1}"
                assertEquals("main size: $where", expectedMain, workout.main.size)
                assertEquals("no repeats: $where", workout.main.size, workout.main.map { it.exercise }.toSet().size)
                workout.allExercises.forEach {
                    assertTrue("${it.exercise.id} level: $where", it.exercise.suits(level))
                    assertTrue("${it.exercise.id} available: $where", it.exercise.isAvailable(workout.venue, p.equipment))
                }
                when (place) {
                    TrainingPlace.Home -> assertEquals(Venue.Home, workout.venue)
                    TrainingPlace.Gym -> assertEquals(Venue.Gym, workout.venue)
                    TrainingPlace.Both -> assertEquals(if (index % 2 == 0) Venue.Gym else Venue.Home, workout.venue)
                }
            }
        }
    }

    @Test
    fun `exercises stay the same within a block and partly change after it`() {
        val p = profile(level = Level.Intermediate, place = TrainingPlace.Gym, days = 4)
        val planner = WorkoutPlanner(p, seed = PlanGenerator.stableSeed(p))
        fun ids(week: Int) = planner.workout(0, week).main.map { it.exercise.id }
        assertEquals(ids(1), ids(2))
        assertEquals(ids(1), ids(4))
        val kept = ids(1).zip(ids(5)).count { (a, b) -> a == b }
        assertTrue("some kept", kept >= 1)
        assertTrue("some changed", kept < ids(1).size)
    }

    // ------------------------------------------------------------ Meals

    @Test
    fun `every day's food fits the diet, the style, the repeat rules and the calories`() {
        val bodies = listOf(
            profile(sex = Sex.Female, age = 60, heightCm = 150.0, weightKg = 45.0), // ~1,200 kcal
            ali, // ~1,900 kcal
            profile(age = 25, heightCm = 190.0, weightKg = 100.0, goal = Goal.BuildMuscle, days = 6), // ~3,900 kcal
        )
        for (diet in DietType.entries) for (style in FoodStyle.entries) for (body in bodies) {
            val p = body.copy(dietType = diet, foodStyle = style, planWeeks = 3)
            val plan = PlanGenerator.generate(p)
            val target = plan.targets.kcal
            plan.days.forEachIndexed { index, day ->
                val where = "$diet $style ${target}kcal day ${index + 1}"
                val meals = day.meals.items.map { it.meal }
                assertTrue("calories ${day.meals.kcal}: $where", abs(day.meals.kcal - target) <= target * 0.05 + 1)
                assertTrue("diet: $where", meals.all { it.fits(diet) })
                assertTrue("style: $where", meals.all { it.fits(style) })
                if (diet == DietType.Veg) assertTrue(meals.none { it.kind != MealKind.Veg })
                assertEquals("one breakfast: $where", 1, meals.count { it.slot == MealSlot.Breakfast })
                assertEquals("one lunch: $where", 1, meals.count { it.slot == MealSlot.Lunch })
                assertEquals("one dinner: $where", 1, meals.count { it.slot == MealSlot.Dinner })
                assertTrue("snacks: $where", meals.count { it.slot == MealSlot.Snack } in 1..3)
                // Nothing eaten in the previous 2 days.
                val recent = plan.days.subList((index - 2).coerceAtLeast(0), index)
                    .flatMap { d -> d.meals.items.map { it.meal.id } }.toSet()
                assertTrue("repeat within 3 days: $where", meals.none { it.id in recent })
                // Protein: close for non-veg; veg is limited by the meal list.
                val proteinShare = day.meals.proteinG.toDouble() / plan.targets.proteinG
                assertTrue("protein $proteinShare: $where", proteinShare >= if (diet == DietType.NonVeg) 0.85 else 0.5)
            }
            for (week in 1..plan.weekCount) {
                val uses = plan.week(week).flatMap { d -> d.meals.items.map { it.meal } }
                    .filter { it.slot == MealSlot.Lunch || it.slot == MealSlot.Dinner }
                    .groupingBy { it.id }.eachCount()
                assertTrue("lunch/dinner more than twice in week $week ($diet $style)", uses.values.all { it <= 2 })
            }
        }
    }

    // ------------------------------------------------------------ Whole plan

    @Test
    fun `the plan covers every day with workouts on training days only`() {
        val plan = PlanGenerator.generate(ali)
        assertEquals(84, plan.days.size)
        assertEquals(ali.startDate, plan.days.first().date)
        assertEquals(LocalDate.of(2027, 2, 7), plan.days.last().date)
        plan.days.forEach { day ->
            assertEquals(day.date.dayOfWeek in ali.trainingDays, day.workout != null)
        }
        assertEquals(listOf(4, 8), plan.recoveryWeeks)
    }

    @Test
    fun `today, week names and days to go`() {
        val plan = PlanGenerator.generate(ali) // Mon 16 Nov 2026 – Sun 7 Feb 2027, 84 days
        val start = ali.startDate

        assertEquals(84, plan.daysToGo(start))
        assertEquals(70, plan.daysToGo(start.plusDays(14)))
        assertEquals(1, plan.daysToGo(plan.endDate))
        assertEquals(0, plan.daysToGo(plan.endDate.plusDays(1)))
        assertEquals(84, plan.daysToGo(start.minusDays(3)))

        assertEquals(1, plan.currentWeek(start.minusDays(3)))
        assertEquals(3, plan.currentWeek(start.plusDays(14)))
        assertEquals(12, plan.currentWeek(plan.endDate.plusDays(30)))

        assertFalse(plan.isFinished(plan.endDate))
        assertTrue(plan.isFinished(plan.endDate.plusDays(1)))
        assertEquals(null, plan.day(start.minusDays(1)))
        assertEquals(start.plusDays(14), plan.day(start.plusDays(14))?.date)

        // Mon/Wed/Fri: after Monday comes Wednesday; after the last Friday there is none.
        assertEquals(start.plusDays(2), plan.nextWorkoutAfter(start)?.date)
        assertEquals(null, plan.nextWorkoutAfter(plan.endDate.minusDays(2)))

        val names = (1..12).map { plan.phase(it) }
        assertEquals(
            listOf(
                WeekPhase.Foundation, WeekPhase.Foundation, WeekPhase.Foundation, WeekPhase.Recovery,
                WeekPhase.Build, WeekPhase.Build, WeekPhase.Build, WeekPhase.Recovery,
                WeekPhase.Peak, WeekPhase.Peak, WeekPhase.Peak, WeekPhase.Peak,
            ),
            names,
        )
        // Short plans never get a "Peak" block.
        val short = PlanGenerator.generate(ali.copy(planWeeks = 6))
        assertEquals(listOf(WeekPhase.Build, WeekPhase.Build), (5..6).map { short.phase(it) })
    }

    @Test
    fun `the same answers always give the same plan`() {
        assertEquals(PlanGenerator.generate(ali), PlanGenerator.generate(ali))
        // The name doesn't change the plan.
        assertEquals(PlanGenerator.generate(ali).days, PlanGenerator.generate(ali.copy(name = "Someone else")).days)
        assertFalse(PlanGenerator.stableSeed(ali) == PlanGenerator.stableSeed(ali.copy(weightKg = 80.0)))
    }

    // ------------------------------------------------------------ Helpers

    private fun <T> assertNotNullAndGet(value: T?): T {
        assertNotNull(value)
        return value!!
    }

    private fun profile(
        sex: Sex = Sex.Male,
        age: Int = 30,
        heightCm: Double = 175.0,
        weightKg: Double = 78.4,
        goal: Goal = Goal.LoseWeight,
        level: Level = Level.Beginner,
        place: TrainingPlace = TrainingPlace.Home,
        equipment: Set<Equipment> = setOf(Equipment.Dumbbells),
        days: Int = 3,
        weeks: Int = 12,
    ) = UserProfile(
        name = "Ali",
        sex = sex,
        ageYears = age,
        heightCm = heightCm,
        weightKg = weightKg,
        heightUnit = HeightUnit.Cm,
        weightUnit = WeightUnit.Kg,
        goal = goal,
        level = level,
        place = place,
        equipment = equipment,
        trainingDays = DAY_SETS.getValue(days),
        dietType = DietType.NonVeg,
        foodStyle = FoodStyle.Mixed,
        planWeeks = weeks,
        reminderTime = null,
        startDate = LocalDate.of(2026, 11, 16), // a Monday
    )

    private companion object {
        val DAY_SETS: Map<Int, Set<DayOfWeek>> = mapOf(
            3 to setOf(MONDAY, WEDNESDAY, FRIDAY),
            4 to setOf(MONDAY, TUESDAY, THURSDAY, FRIDAY),
            5 to setOf(MONDAY, TUESDAY, WEDNESDAY, FRIDAY, SATURDAY),
            6 to setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY),
        )
    }
}
