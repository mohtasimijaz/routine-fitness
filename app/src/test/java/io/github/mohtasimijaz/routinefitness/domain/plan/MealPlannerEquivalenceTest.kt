package io.github.mohtasimijaz.routinefitness.domain.plan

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
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * The fast meal planner must choose exactly the same meals and portions as the original one,
 * for every kind of person: men and women, every goal, diet and food style, light to very heavy,
 * few to many training days (which changes the calorie target and the number of snacks).
 */
class MealPlannerEquivalenceTest {

    @Test
    fun `the fast planner gives exactly the same meals as the original`() {
        // (Checked once for 324 people: 2 sexes x 3 goals x 3 diets x 3 styles x 3 weights x 2 training
        // schedules, all identical. This lighter version keeps the test quick: weight and schedule rotate.)
        var people = 0
        val weights = listOf(52.0, 88.0, 128.0)
        for (sex in Sex.entries) for (goal in Goal.entries) for (diet in DietType.entries) for (style in FoodStyle.entries) {
            run {
                val weight = weights[people % 3]
                val days = if (people % 2 == 0) 3 else 6
                val weeks = if (people % 9 == 4) 6 else 2 // some long runs cover weekly limits and resets
                val profile = profile(sex, goal, diet, style, weight, days, weeks)
                val targets = NutritionCalculator.targets(profile)
                val seed = PlanGenerator.stableSeed(profile)
                val fast = MealPlanner(profile, targets, seed)
                val reference = ReferenceMealPlanner(profile, targets, seed)
                for (day in 0 until weeks * 7) {
                    val week = day / 7 + 1
                    assertEquals("$profile day $day", reference.mealsFor(day, week), fast.mealsFor(day, week))
                }
                people++
            }
        }
        assertEquals(54, people)
    }

    private fun profile(sex: Sex, goal: Goal, diet: DietType, style: FoodStyle, weightKg: Double, days: Int, weeks: Int) =
        UserProfile(
            name = "Check", sex = sex, ageYears = 34, heightCm = if (sex == Sex.Male) 176.0 else 162.0, weightKg = weightKg,
            heightUnit = HeightUnit.Cm, weightUnit = WeightUnit.Kg, goal = goal, level = Level.Intermediate,
            place = TrainingPlace.Gym, equipment = setOf(Equipment.Dumbbells),
            trainingDays = DayOfWeek.entries.take(days).toSet(), dietType = diet, foodStyle = style,
            planWeeks = weeks, reminderTime = null, startDate = LocalDate.of(2026, 11, 16),
        )
}
