package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.library.Meal
import io.github.mohtasimijaz.routinefitness.data.library.MealLibrary
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Swapping a meal for a similar one: same meal time, same diet type and
 * food style, not already eaten that day, closest in calories first.
 * The new portion is sized to keep the day's calories the same.
 */
object MealSwapper {

    /** All meals that could replace [original] (including the original itself), closest first. */
    fun choices(profile: UserProfile, original: Meal, day: List<MealPortion>, position: Int): List<Meal> {
        val elsewhereToday = day.filterIndexed { i, _ -> i != position }.map { it.meal.id }.toSet()
        return MealLibrary.all
            .filter { it.slot == original.slot && it.fits(profile.dietType) && it.fits(profile.foodStyle) }
            .filter { it.id !in elsewhereToday }
            .sortedWith(compareBy<Meal> { abs(it.kcal - original.kcal) }.thenBy { it.id })
    }

    /**
     * The next swap from [current], cycling through the choices; returns to [original]
     * after the last one. Null when nothing else fits.
     */
    fun next(profile: UserProfile, original: MealPortion, current: MealPortion, day: List<MealPortion>, position: Int): MealPortion? {
        val options = choices(profile, original.meal, day, position)
        if (options.size < 2) return null
        val index = options.indexOfFirst { it.id == current.meal.id }
        val meal = options[(index + 1).mod(options.size)]
        if (meal.id == original.meal.id) return original
        return MealPortion(meal, quartersFor(meal, original.kcal))
    }

    /** Portion (in quarters) that gives about [kcal]: from ¾ up to 2½ portions. */
    fun quartersFor(meal: Meal, kcal: Double): Int = (kcal * 4 / meal.kcal).roundToInt().coerceIn(3, 10)
}

/** The day's meals with the user's swaps applied ([swaps] maps position to the chosen portion). */
fun DayMeals.withSwaps(swaps: Map<Int, MealPortion>): DayMeals =
    if (swaps.isEmpty()) this else DayMeals(items.mapIndexed { i, portion -> swaps[i] ?: portion })
