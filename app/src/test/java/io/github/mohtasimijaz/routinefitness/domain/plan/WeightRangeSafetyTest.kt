package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.library.ExerciseLibrary
import io.github.mohtasimijaz.routinefitness.data.log.WeightEntry
import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.domain.progress.CalorieCheck
import io.github.mohtasimijaz.routinefitness.domain.progress.WeightProgress
import io.github.mohtasimijaz.routinefitness.ui.onboarding.OnboardingDraft
import io.github.mohtasimijaz.routinefitness.ui.onboarding.OnboardingPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Underweight and overweight people get safe advice for every goal
 * (sources in notes/verification/diet-and-exercise-verification.md, section 6).
 */
class WeightRangeSafetyTest {

    private val day = LocalDate.of(2026, 11, 16)

    private fun draft(cm: String, kg: String, goal: Goal?, sex: Sex = Sex.Male, level: Level = Level.Beginner, place: TrainingPlace = TrainingPlace.Home) =
        OnboardingDraft(
            name = "A", sex = sex, ageText = "25", heightCmText = cm, weightText = kg,
            goal = goal, level = level, place = place, equipment = Equipment.entries.toSet(),
            trainingDays = OnboardingDraft.suggestedDays(level), dietType = DietType.NonVeg, foodStyle = FoodStyle.Mixed,
        )

    private fun profile(cm: String, kg: String, goal: Goal, sex: Sex = Sex.Male): UserProfile = draft(cm, kg, goal, sex).toProfile(day)

    private fun maintenance(p: UserProfile) = NutritionCalculator.targets(p).maintenanceKcal

    // ---------------------------------------------------------------- Underweight

    @Test
    fun `underweight people are not offered lose weight`() {
        val thin = draft("165", "45", goal = null) // Body Mass Index 16.5
        assertTrue(thin.isUnderweight)
        assertEquals(listOf(Goal.BuildMuscle, Goal.StayFit), thin.allowedGoals)
        // Chosen before the weight was changed: the goal page must be answered again.
        assertFalse(thin.copy(goal = Goal.LoseWeight).isComplete(OnboardingPage.Goal))
        assertTrue(thin.copy(goal = Goal.StayFit).isComplete(OnboardingPage.Goal))
        // At 18.5 and above everything is offered.
        assertEquals(Goal.entries.toList(), draft("165", "51", goal = null).allowedGoals) // 18.7
    }

    @Test
    fun `underweight stay fit and build muscle add about 400 kcal so weight goes up slowly`() {
        listOf(Sex.Male, Sex.Female).forEach { sex ->
            val stayFit = profile("160", "35", Goal.StayFit, sex) // Body Mass Index 13.7
            val build = profile("160", "35", Goal.BuildMuscle, sex)
            val stayKcal = NutritionCalculator.targets(stayFit).kcal
            assertTrue("$sex stay fit $stayKcal vs ${maintenance(stayFit)}", stayKcal - maintenance(stayFit) in 375..425)
            assertTrue(NutritionCalculator.targets(build).kcal >= stayKcal)
        }
        // NHS range: 300–500 extra a day.
        assertTrue(NutritionCalculator.UNDERWEIGHT_EXTRA_KCAL in 300..500)
    }

    @Test
    fun `an old underweight lose-weight profile never gets a calorie cut`() {
        val p = profile("165", "45", Goal.LoseWeight)
        assertTrue(NutritionCalculator.targets(p).kcal > maintenance(p))
    }

    @Test
    fun `underweight weight goal is gaining, and the calorie check aims for 0,25 to 0,5 kg a week`() {
        val p = profile("160", "40", Goal.StayFit)
        assertEquals(WeightProgress.Aim.Gain, WeightProgress.aim(p))
        val aim = CalorieCheck.aim(p, 40.0)
        assertEquals(0.25 / 40 * 100, aim.start, 1e-9)
        assertEquals(0.5 / 40 * 100, aim.endInclusive, 1e-9)
        // Once the latest weight is in the healthy range, Stay fit aims for a steady weight again.
        assertEquals(CalorieCheck.aim(Goal.StayFit), CalorieCheck.aim(p, 50.0)) // 19.5
    }

    @Test
    fun `losing below the healthy range stops the calorie cuts`() {
        val p = profile("165", "52", Goal.LoseWeight) // 19.1 at the start
        val entries = listOf(WeightEntry(day.plusDays(20).toEpochDay(), 49.5)) // 18.2
        val result = CalorieCheck.evaluate(p, entries, day.plusDays(21))
        assertTrue(result is CalorieCheck.BelowHealthyRange)
    }

    // ---------------------------------------------------------------- Overweight and obesity

    @Test
    fun `weight loss cut is 20 percent but never more than 750 kcal`() {
        val usual = profile("175", "80", Goal.LoseWeight)
        val usualTarget = NutritionCalculator.targets(usual)
        assertEquals(NutritionCalculator.roundToNearest50(usualTarget.maintenanceKcal * 0.8), usualTarget.kcal)

        val big = profile("180", "200", Goal.LoseWeight) // Body Mass Index 61.7
        val t = NutritionCalculator.targets(big)
        assertTrue("cut ${t.maintenanceKcal - t.kcal}", t.maintenanceKcal - t.kcal in 725..775)
    }

    @Test
    fun `big people aim to lose no more than 0,5 to 1 kg a week`() {
        val big = profile("180", "200", Goal.LoseWeight)
        val aim = CalorieCheck.aim(big, 200.0)
        assertEquals(-1.0 / 200 * 100, aim.start, 1e-9) // -0.5% = 1 kg
        assertEquals(-0.5 / 200 * 100, aim.endInclusive, 1e-9)
        // Smaller people keep 0.5–1% of their weight (which is under 1 kg).
        assertEquals(-1.0..-0.5, CalorieCheck.aim(profile("170", "70", Goal.LoseWeight), 70.0))
    }

    @Test
    fun `stay fit with a Body Mass Index of 25 or more mentions lose weight`() {
        assertFalse(draft("175", "76", Goal.StayFit).showsOverweightStayFitTip) // 24.8
        assertTrue(draft("175", "77", Goal.StayFit).showsOverweightStayFitTip) // 25.1
        assertFalse(draft("175", "90", Goal.LoseWeight).showsOverweightStayFitTip)
    }

    @Test
    fun `no jumping moves from a Body Mass Index of 30, other people keep them`() {
        assertTrue(HIGH_IMPACT_IDS.all { id -> ExerciseLibrary.all.any { it.id == id } })
        fun ids(cm: String, kg: String, level: Level, place: TrainingPlace) = Goal.entries.flatMap { goal ->
            PlanGenerator.generate(draft(cm, kg, goal, level = level, place = place).toProfile(day)).days
                .mapNotNull { it.workout }.flatMap { w -> w.allExercises.map { it.exercise.id } }
        }.toSet()
        Level.entries.forEach { level ->
            TrainingPlace.entries.forEach { place ->
                val heavy = ids("170", "95", level, place) // 32.9
                assertTrue("$level $place: ${heavy intersect HIGH_IMPACT_IDS}", (heavy intersect HIGH_IMPACT_IDS).isEmpty())
            }
        }
        // A healthy-weight person still gets them (jumping jacks / high knees warm-ups).
        assertTrue((ids("175", "70", Level.Intermediate, TrainingPlace.Home) intersect HIGH_IMPACT_IDS).isNotEmpty())
    }
}
