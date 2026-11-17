package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.library.MealKind
import io.github.mohtasimijaz.routinefitness.data.library.MealSlot
import io.github.mohtasimijaz.routinefitness.data.library.Venue
import io.github.mohtasimijaz.routinefitness.data.log.WeightEntry
import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.HeightUnit
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.ProfileLimits
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import io.github.mohtasimijaz.routinefitness.domain.progress.CalorieCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

/**
 * Stress test: plans for hundreds of random people across the whole range of allowed answers,
 * plus the extreme corners, checking every rule on every day. Any broken rule is collected
 * and reported together, so one run shows everything that needs fixing.
 */
class PlanStressTest {

    private val problems = mutableListOf<String>()
    private fun check(ok: Boolean, what: () -> String) {
        if (!ok && problems.size < 60) problems += what()
    }

    private fun randomProfile(r: Random): UserProfile {
        val place = TrainingPlace.entries.random(r)
        return UserProfile(
            name = "P", sex = Sex.entries.random(r),
            ageYears = r.nextInt(ProfileLimits.AGE_YEARS.first, ProfileLimits.AGE_YEARS.last + 1),
            heightCm = r.nextInt(ProfileLimits.HEIGHT_CM.first, ProfileLimits.HEIGHT_CM.last + 1).toDouble(),
            weightKg = r.nextInt(ProfileLimits.WEIGHT_KG.first * 10, ProfileLimits.WEIGHT_KG.last * 10 + 1) / 10.0,
            heightUnit = HeightUnit.entries.random(r), weightUnit = WeightUnit.entries.random(r),
            goal = Goal.entries.random(r), level = Level.entries.random(r), place = place,
            equipment = if (place.usesHomeEquipment) Equipment.entries.filter { r.nextBoolean() }.toSet() else emptySet(),
            trainingDays = DayOfWeek.values().toList().shuffled(r).take(r.nextInt(3, 7)).toSet(),
            dietType = DietType.entries.random(r), foodStyle = FoodStyle.entries.random(r),
            planWeeks = if (r.nextInt(5) == 0) r.nextInt(40, 53) else r.nextInt(1, 17),
            reminderTime = null,
            startDate = LocalDate.of(2026, 1, 1).plusDays(r.nextLong(0, 365L * 4)),
        )
    }

    /** The extreme corners of the allowed answers. */
    private fun corners(): List<UserProfile> {
        val base = randomProfile(Random(1)).copy(planWeeks = 4)
        val out = mutableListOf<UserProfile>()
        for (sex in Sex.entries) for (goal in Goal.entries) for (diet in DietType.entries) for (style in FoodStyle.entries) {
            for ((age, cm, kg) in listOf(
                Triple(18, 230.0, 250.0), // biggest calorie need
                Triple(80, 120.0, 35.0), // smallest
                Triple(80, 230.0, 35.0), // very tall and very light
                Triple(18, 120.0, 250.0), // very short and very heavy
            )) for (days in listOf(3, 6)) {
                out += base.copy(
                    sex = sex, goal = goal, dietType = diet, foodStyle = style, ageYears = age, heightCm = cm, weightKg = kg,
                    trainingDays = DayOfWeek.values().toList().take(days).toSet(),
                )
            }
        }
        return out
    }

    private fun checkPlan(p: UserProfile) {
        val who = "${p.sex} ${p.ageYears}y ${p.heightCm.toInt()}cm ${p.weightKg}kg ${p.goal} ${p.level} ${p.place} ${p.equipment} " +
            "${p.trainingDays.size}d ${p.dietType} ${p.foodStyle} ${p.planWeeks}w"
        val plan = try {
            PlanGenerator.generate(p)
        } catch (e: Throwable) {
            check(false) { "CRASH $who: $e" }
            return
        }
        val t = plan.targets
        check(t.kcal >= NutritionCalculator.floorKcal(p.sex)) { "kcal below floor ${t.kcal}: $who" }
        check(t.proteinG > 0 && t.carbsG > 0 && t.fatG > 0) { "macro not positive $t: $who" }
        check(t.proteinG * 4 <= t.kcal * NutritionCalculator.MAX_PROTEIN_SHARE + 2) { "protein over 35% $t: $who" }

        check(plan.days.size == p.planWeeks * 7) { "day count ${plan.days.size}: $who" }
        val lunchDinnerWeekly = mutableMapOf<Pair<Int, String>, Int>()
        plan.days.forEachIndexed { i, day ->
            val where = "$who day ${i + 1}"
            check(day.date == p.startDate.plusDays(i.toLong())) { "date: $where" }
            check(day.weekNumber == i / 7 + 1) { "week number ${day.weekNumber}: $where" }
            check((day.workout != null) == (day.date.dayOfWeek in p.trainingDays)) { "workout on wrong day: $where" }

            day.workout?.let { w ->
                check(w.main.isNotEmpty() && w.warmUp.isNotEmpty() && w.stretches.isNotEmpty()) { "empty workout part: $where" }
                check(w.main.map { it.exercise.id }.toSet().size == w.main.size) { "repeated exercise: $where" }
                check(w.estimatedMinutes in 15..120) { "workout ${w.estimatedMinutes} min: $where" }
                when (p.place) {
                    TrainingPlace.Home -> check(w.venue == Venue.Home) { "venue: $where" }
                    TrainingPlace.Gym -> check(w.venue == Venue.Gym) { "venue: $where" }
                    TrainingPlace.Both -> Unit
                }
                w.allExercises.forEach { e ->
                    check(e.exercise.isAvailable(w.venue, p.equipment)) { "${e.exercise.id} not available: $where" }
                    check(e.exercise.suits(p.level)) { "${e.exercise.id} wrong level: $where" }
                    check(e.sets >= 1 && e.target >= 1 && e.restSeconds >= 0) { "${e.exercise.id} sets/target/rest: $where" }
                }
            }

            val items = day.meals.items
            check(abs(day.meals.kcal - t.kcal) <= t.kcal * 0.05 + 1) { "kcal ${day.meals.kcal} vs ${t.kcal}: $where" }
            check(items.count { it.meal.slot == MealSlot.Breakfast } == 1) { "breakfasts: $where" }
            check(items.count { it.meal.slot == MealSlot.Lunch } == 1) { "lunches: $where" }
            check(items.count { it.meal.slot == MealSlot.Dinner } == 1) { "dinners: $where" }
            val maxSnacks = if (t.kcal > MealPlanner.EXTREME_TARGET_KCAL) 4 else 3
            check(items.count { it.meal.slot == MealSlot.Snack } in 1..maxSnacks) { "snacks: $where" }
            check(items.all { it.meal.fits(p.dietType) && it.meal.fits(p.foodStyle) }) { "diet/style: $where" }
            if (p.dietType == DietType.Veg) check(items.all { it.meal.kind == MealKind.Veg }) { "non-veg food: $where" }
            check(items.all { it.quarters in 3..16 }) { "portion size ${items.map { it.quarters }}: $where" }
            val proteinShare = day.meals.proteinG.toDouble() / t.proteinG
            // Extreme bodies can have protein targets near 35% of calories; one day may dip to about 70%.
            check(proteinShare >= if (p.dietType == DietType.NonVeg) 0.7 else 0.5) { "protein ${"%.2f".format(proteinShare)}: $where" }
            val recent = plan.days.subList((i - 2).coerceAtLeast(0), i).flatMap { d -> d.meals.items.map { it.meal.id } }.toSet()
            check(items.none { it.meal.id in recent }) { "meal repeated within 3 days: $where" }
            items.filter { it.meal.slot == MealSlot.Lunch || it.meal.slot == MealSlot.Dinner }.forEach {
                val key = day.weekNumber to it.meal.id
                lunchDinnerWeekly[key] = (lunchDinnerWeekly[key] ?: 0) + 1
            }

            // Swapping any meal keeps the meal time, the diet and the style.
            if (i % 9 == 0) items.forEachIndexed { pos, original ->
                MealSwapper.next(p, original, original, items, pos)?.let { s ->
                    check(s.meal.slot == original.meal.slot && s.meal.fits(p.dietType) && s.meal.fits(p.foodStyle)) { "swap: $where" }
                }
            }
        }
        check(lunchDinnerWeekly.values.all { it <= 2 }) { "lunch/dinner more than twice a week: $who" }
        // Walking + cardio: at least 150 minutes in every full week.
        plan.days.chunked(7).filter { it.size == 7 }.forEachIndexed { w, week ->
            val minutes = week.sumOf { DailyWalk.minutes(p.goal, it) + (it.workout?.finisher?.target ?: 0) }
            check(minutes >= 150) { "only $minutes active min in week ${w + 1}: $who" }
        }
    }

    @Test
    fun `hundreds of random people get a valid plan on every day`() {
        val r = Random(20261117)
        val times = mutableListOf<Long>()
        repeat(400) {
            val p = randomProfile(r)
            val t0 = System.nanoTime()
            checkPlan(p)
            times += (System.nanoTime() - t0) / 1_000_000
        }
        println(String.format(Locale.US, "400 random plans: avg %d ms, max %d ms (JVM, includes checks)", times.average().toLong(), times.max()))
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `the extreme corners of the allowed answers get a valid plan`() {
        val list = corners()
        list.forEach(::checkPlan)
        println("${list.size} corner profiles checked")
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `the same answers always give exactly the same plan`() {
        val r = Random(7)
        repeat(25) {
            val p = randomProfile(r).copy(planWeeks = r.nextInt(1, 13))
            assertEquals(PlanGenerator.generate(p), PlanGenerator.generate(p))
        }
    }

    @Test
    fun `the calorie check stays within its safety limits for random weigh-ins`() {
        val r = Random(99)
        repeat(3000) {
            val p = randomProfile(r).copy(planWeeks = 12, startDate = LocalDate.of(2026, 1, 5))
            val today = p.startDate.plusDays(r.nextLong(0, 84))
            // Random weigh-ins, including big jumps, gaps and repeats on the same day.
            val entries = (0 until r.nextInt(0, 20)).map {
                WeightEntry(p.startDate.plusDays(r.nextLong(0, 90)).toEpochDay(), (p.weightKg + r.nextDouble(-8.0, 8.0)).coerceIn(35.0, 250.0))
            }.distinctBy { it.epochDay }
            val result = try {
                CalorieCheck.evaluate(p, entries, today)
            } catch (e: Throwable) {
                check(false) { "CRASH calorie check: $e" }
                return@repeat
            }
            if (result is CalorieCheck.Adjust) {
                check(abs(result.changeKcal) in 100..200) { "change ${result.changeKcal}" }
                val after = CalorieCheck.apply(p, result.changeKcal, today)
                val kcal = NutritionCalculator.targets(after).kcal
                check(kcal >= NutritionCalculator.floorKcal(p.sex)) { "below floor after change: $kcal" }
                check(abs(after.calorieAdjustmentKcal) <= 500) { "adjustment ${after.calorieAdjustmentKcal}" }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
