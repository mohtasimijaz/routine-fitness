package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.library.MealKind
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.abs

class MealSwapperTest {

    private fun profile(diet: DietType, style: FoodStyle) = UserProfile(
        name = "", sex = Sex.Female, ageYears = 28, heightCm = 162.0, weightKg = 60.0,
        heightUnit = HeightUnit.Cm, weightUnit = WeightUnit.Kg, goal = Goal.StayFit, level = Level.Beginner,
        place = TrainingPlace.Home, equipment = emptySet<Equipment>(),
        trainingDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
        dietType = diet, foodStyle = style, planWeeks = 2, reminderTime = null, startDate = LocalDate.of(2026, 11, 16),
    )

    @Test
    fun `swaps keep the meal time, diet and style, and about the same calories`() {
        for (diet in DietType.entries) for (style in FoodStyle.entries) {
            val p = profile(diet, style)
            val day = PlanGenerator.generate(p).days.first().meals.items
            day.forEachIndexed { position, original ->
                val swapped = assertNotNullAndGet(MealSwapper.next(p, original, original, day, position))
                assertNotEquals(original.meal.id, swapped.meal.id)
                assertEquals(original.meal.slot, swapped.meal.slot)
                assertTrue(swapped.meal.fits(diet) && swapped.meal.fits(style))
                if (diet == DietType.Veg) assertEquals(MealKind.Veg, swapped.meal.kind)
                // Not something already eaten that day.
                assertTrue(day.filterIndexed { i, _ -> i != position }.none { it.meal.id == swapped.meal.id })
                // Close to the original calories (portions move in quarters, so not exact).
                assertTrue("$diet $style ${original.meal.id}", abs(swapped.kcal - original.kcal) / original.kcal <= 0.20)
            }
        }
    }

    @Test
    fun `swapping again cycles through the choices and back to the original`() {
        val p = profile(DietType.NonVeg, FoodStyle.Mixed)
        val day = PlanGenerator.generate(p).days.first().meals.items
        val original = day[0]
        val count = MealSwapper.choices(p, original.meal, day, 0).size
        var current = original
        val seen = mutableSetOf<String>()
        repeat(count) {
            current = MealSwapper.next(p, original, current, day, 0)!!
            seen += current.meal.id
        }
        assertEquals(original, current)
        assertEquals(count, seen.size)
    }

    @Test
    fun `swaps are applied by position`() {
        val p = profile(DietType.VegEggs, FoodStyle.Pakistani)
        val meals = PlanGenerator.generate(p).days.first().meals
        val swap = MealSwapper.next(p, meals.items[1], meals.items[1], meals.items, 1)!!
        val applied = meals.withSwaps(mapOf(1 to swap))
        assertEquals(swap, applied.items[1])
        assertEquals(meals.items[0], applied.items[0])
    }

    private fun <T> assertNotNullAndGet(value: T?): T {
        assertNotNull(value)
        return value!!
    }
}
