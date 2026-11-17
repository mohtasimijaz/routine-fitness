package io.github.mohtasimijaz.routinefitness.data.library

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
import io.github.mohtasimijaz.routinefitness.domain.plan.DailyWalk
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanGenerator
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class NutritionDataTest {

    @Test
    fun `every meal has its ingredients with amounts`() {
        MealLibrary.all.forEach { meal ->
            val items = MealRecipes.forMeal(meal.id)
            assertTrue("${meal.id} has no ingredients", items.isNotEmpty())
            assertTrue("${meal.id} has an empty amount", items.all { it.grams > 0f })
        }
    }

    @Test
    fun `every style and diet has both Pakistani and international choices at every meal`() {
        for (diet in DietType.entries) for (style in listOf(FoodStyle.Pakistani, FoodStyle.International)) {
            MealSlot.entries.forEach { slot ->
                val count = MealLibrary.all.count { it.slot == slot && it.fits(diet) && it.fits(style) }
                assertTrue("$diet $style $slot: only $count meals", count >= 6)
            }
        }
    }

    @Test
    fun `walking reaches at least 150 minutes a week for every goal and schedule`() {
        for (goal in Goal.entries) for (days in 3..6) {
            val profile = UserProfile(
                name = "W", sex = Sex.Female, ageYears = 40, heightCm = 160.0, weightKg = 70.0,
                heightUnit = HeightUnit.Cm, weightUnit = WeightUnit.Kg, goal = goal, level = Level.Beginner,
                place = TrainingPlace.Home, equipment = setOf(Equipment.Dumbbells),
                trainingDays = DayOfWeek.entries.take(days).toSet(), dietType = DietType.Veg, foodStyle = FoodStyle.Mixed,
                planWeeks = 4, reminderTime = null, startDate = LocalDate.of(2026, 11, 16),
            )
            val plan = PlanGenerator.generate(profile)
            plan.days.chunked(7).forEach { week ->
                val minutes = week.sumOf { day -> DailyWalk.minutes(goal, day) + (day.workout?.finisher?.target ?: 0) }
                assertTrue("$goal, $days days: $minutes min", minutes >= 150)
            }
        }
    }
}
