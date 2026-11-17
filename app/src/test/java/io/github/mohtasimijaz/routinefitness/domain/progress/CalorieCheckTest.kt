package io.github.mohtasimijaz.routinefitness.domain.progress

import io.github.mohtasimijaz.routinefitness.data.log.WeightEntry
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
import io.github.mohtasimijaz.routinefitness.domain.plan.NutritionCalculator
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class CalorieCheckTest {

    private val start = LocalDate.of(2026, 11, 2)

    private fun profile(goal: Goal = Goal.LoseWeight, sex: Sex = Sex.Male, weightKg: Double = 80.0) = UserProfile(
        name = "C", sex = sex, ageYears = 30, heightCm = 175.0, weightKg = weightKg,
        heightUnit = HeightUnit.Cm, weightUnit = WeightUnit.Kg, goal = goal, level = Level.Beginner,
        place = TrainingPlace.Home, equipment = setOf(Equipment.Dumbbells),
        trainingDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
        dietType = DietType.NonVeg, foodStyle = FoodStyle.Mixed, planWeeks = 12,
        reminderTime = null, startDate = start,
    )

    /** Weigh-ins every 3 days from day 7 to [lastDay], changing [kgPerWeek] from [startKg]. */
    private fun weighIns(startKg: Double, kgPerWeek: Double, lastDay: Int = 28) =
        (7..lastDay step 3).map { day -> WeightEntry(start.plusDays(day.toLong()).toEpochDay(), startKg + kgPerWeek * (day - 7) / 7.0) }

    private val today = start.plusDays(28)

    @Test
    fun `waits for at least two weeks of weigh-ins after the first week`() {
        val early = CalorieCheck.evaluate(profile(), weighIns(80.0, -0.6, lastDay = 16), start.plusDays(16))
        assertEquals(CalorieCheck.NeedMoreData(start.plusDays(21)), early)
        assertTrue(CalorieCheck.evaluate(profile(), emptyList(), today) is CalorieCheck.NeedMoreData)
    }

    @Test
    fun `losing 0_5 to 1 percent a week is on track`() {
        val result = CalorieCheck.evaluate(profile(), weighIns(80.0, -0.6), today) // -0.75 % a week
        assertTrue(result.toString(), result is CalorieCheck.OnTrack)
    }

    @Test
    fun `losing too slowly suggests eating a little less, losing too fast a little more`() {
        val slow = CalorieCheck.evaluate(profile(), weighIns(80.0, -0.1), today)
        assertTrue(slow.toString(), slow is CalorieCheck.Adjust && slow.changeKcal in -200..-100)
        val fast = CalorieCheck.evaluate(profile(), weighIns(80.0, -1.5), today)
        assertTrue(fast.toString(), fast is CalorieCheck.Adjust && fast.changeKcal in 100..200)
    }

    @Test
    fun `building muscle without gaining suggests eating a little more`() {
        val result = CalorieCheck.evaluate(profile(goal = Goal.BuildMuscle), weighIns(80.0, 0.0), today)
        assertTrue(result.toString(), result is CalorieCheck.Adjust && result.changeKcal in 100..200)
        val onTrack = CalorieCheck.evaluate(profile(goal = Goal.BuildMuscle), weighIns(80.0, 0.3), today)
        assertTrue(onTrack.toString(), onTrack is CalorieCheck.OnTrack)
    }

    @Test
    fun `never goes below the safety floor`() {
        // A small, light woman losing weight: her target is already at 1,200 kcal.
        val small = profile(sex = Sex.Female, weightKg = 48.0).copy(heightCm = 150.0, ageYears = 60)
        assertEquals(NutritionCalculator.MIN_KCAL_WOMEN, NutritionCalculator.targets(small).kcal)
        val result = CalorieCheck.evaluate(small, weighIns(48.0, 0.0), today)
        assertTrue(result.toString(), result is CalorieCheck.AtSafeLimit)
    }

    @Test
    fun `accepting a change updates the target, the plan and the next check date`() {
        val before = profile()
        val after = CalorieCheck.apply(before, -150, today)
        assertEquals(NutritionCalculator.targets(before).kcal - 150, NutritionCalculator.targets(after).kcal)
        assertEquals(today, after.calorieCheckFrom)
        assertNotEquals(PlanGenerator.mealsKey(before), PlanGenerator.mealsKey(after))
        // The workouts don't change, only the food.
        assertEquals(PlanGenerator.generate(before).days.map { it.workout }, PlanGenerator.generate(after).days.map { it.workout })
        // Weigh-ins before the change no longer count.
        assertTrue(CalorieCheck.evaluate(after, weighIns(80.0, -0.1), today) is CalorieCheck.NeedMoreData)
    }

    @Test
    fun `changing answers keeps the change only if the calorie basis stays the same`() {
        val adjusted = CalorieCheck.apply(profile(), -150, today)
        val newReminder = adjusted.copy(calorieAdjustmentKcal = 0, calorieCheckFrom = null, foodStyle = FoodStyle.Pakistani)
        assertEquals(-150, CalorieCheck.carryOver(adjusted, newReminder).calorieAdjustmentKcal)
        val newWeight = newReminder.copy(weightKg = 77.0)
        assertEquals(0, CalorieCheck.carryOver(adjusted, newWeight).calorieAdjustmentKcal)
    }
}
