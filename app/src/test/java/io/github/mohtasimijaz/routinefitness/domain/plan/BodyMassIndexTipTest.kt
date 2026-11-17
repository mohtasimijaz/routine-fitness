package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.domain.progress.CalorieCheck
import io.github.mohtasimijaz.routinefitness.ui.onboarding.OnboardingDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** "Build muscle" with a Body Mass Index of 30 or more: the optional no-extra-calories plan. */
class BodyMassIndexTipTest {

    private fun draft(cm: String, kg: String, goal: Goal = Goal.BuildMuscle) = OnboardingDraft(
        name = "A", sex = Sex.Male, ageText = "30", heightCmText = cm, weightText = kg,
        goal = goal, level = Level.Beginner, place = TrainingPlace.Gym, equipment = setOf(Equipment.Dumbbells),
        trainingDays = OnboardingDraft.suggestedDays(Level.Beginner), dietType = DietType.NonVeg, foodStyle = FoodStyle.Mixed,
    )

    private val day = LocalDate.of(2026, 11, 16)

    @Test
    fun `Body Mass Index is weight divided by height squared`() {
        assertEquals(24.9, NutritionCalculator.bodyMassIndex(72.0, 170.0), 0.05)
        assertEquals(32.9, NutritionCalculator.bodyMassIndex(95.0, 170.0), 0.05)
        assertEquals(47.3, NutritionCalculator.bodyMassIndex(250.0, 230.0), 0.05)
    }

    @Test
    fun `the tip shows only for build muscle from a Body Mass Index of 30`() {
        assertFalse(draft("170", "86").showsMaintenanceTip) // 29.8
        assertTrue(draft("170", "87").showsMaintenanceTip) // 30.1
        assertFalse(draft("170", "95", Goal.LoseWeight).showsMaintenanceTip)
        assertFalse(draft("170", "95", Goal.StayFit).showsMaintenanceTip)
        assertFalse(draft("", "95").showsMaintenanceTip) // height not entered yet
    }

    @Test
    fun `choosing it removes the extra 10 percent, and only that`() {
        val extra = draft("170", "95").toProfile(day)
        val atMaintenance = draft("170", "95").copy(buildAtMaintenance = true).toProfile(day)
        assertFalse(extra.buildMuscleAtMaintenance)
        assertTrue(atMaintenance.buildMuscleAtMaintenance)
        val t = NutritionCalculator.targets(atMaintenance)
        // Calories = what the body uses (rounded to the nearest 50).
        assertTrue("${t.kcal} vs ${t.maintenanceKcal}", kotlin.math.abs(t.kcal - t.maintenanceKcal) <= 25)
        assertTrue(NutritionCalculator.targets(extra).kcal > t.kcal)
        // Protein stays at the build-muscle level (2.0 g per kg, from the weight at Body Mass Index 30).
        assertEquals(NutritionCalculator.targets(extra).proteinG, t.proteinG)
        // The workouts don't change.
        assertEquals(PlanGenerator.generate(extra).days.map { it.workout }, PlanGenerator.generate(atMaintenance).days.map { it.workout })
    }

    @Test
    fun `the choice is dropped if the tip no longer applies`() {
        // Chosen, then the goal changed to stay fit, or the weight changed to below 30.
        assertFalse(draft("170", "95", Goal.StayFit).copy(buildAtMaintenance = true).toProfile(day).buildMuscleAtMaintenance)
        assertFalse(draft("170", "80").copy(buildAtMaintenance = true).toProfile(day).buildMuscleAtMaintenance)
        // Kept when the answers are opened again.
        val saved = draft("170", "95").copy(buildAtMaintenance = true).toProfile(day)
        assertTrue(OnboardingDraft.from(saved).buildAtMaintenance)
        // A new plan starts without it.
        assertFalse(OnboardingDraft.from(saved).forNewPlan().buildAtMaintenance)
    }

    @Test
    fun `the calorie check aims for a steady weight at maintenance`() {
        val atMaintenance = draft("170", "95").copy(buildAtMaintenance = true).toProfile(day)
        assertEquals(CalorieCheck.aim(Goal.StayFit), CalorieCheck.aim(atMaintenance))
        assertEquals(CalorieCheck.aim(Goal.BuildMuscle), CalorieCheck.aim(draft("170", "95").toProfile(day)))
        // Changing this choice resets any earlier calorie-check adjustment (the formula changed).
        val adjusted = CalorieCheck.apply(atMaintenance, -150, day)
        assertEquals(0, CalorieCheck.carryOver(adjusted, adjusted.copy(buildMuscleAtMaintenance = false)).calorieAdjustmentKcal)
    }
}
