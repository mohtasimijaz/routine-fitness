package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.library.Meal
import io.github.mohtasimijaz.routinefitness.data.library.MealLibrary
import io.github.mohtasimijaz.routinefitness.data.library.MealSlot
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * TEST ONLY: the original, simple (slow) meal planner, kept word for word from before the
 * speed-up. MealPlannerEquivalenceTest checks the fast MealPlanner always chooses exactly
 * the same meals and portions as this one.
 *
 * Picks each day's meals and portion sizes (the approved diet rules):
 * breakfast, lunch, dinner and 1–2 snacks; only meals that fit the diet type
 * and food style; no meal again within 3 days; the same lunch or dinner at
 * most twice a week; portions chosen to land within ±5% of the calorie target.
 *
 * Call [mealsFor] for each day in order, because it remembers recent meals.
 */
internal class ReferenceMealPlanner(
    profile: UserProfile,
    private val targets: NutritionTargets,
    private val seed: Long,
) {
    private val pools: Map<MealSlot, List<Meal>> = MealSlot.entries.associateWith { slot ->
        MealLibrary.all.filter { it.slot == slot && it.fits(profile.dietType) && it.fits(profile.foodStyle) }
    }

    /** High targets (big, active people) may need bigger portions and a 3rd snack. */
    private val portions = when {
        targets.kcal > MealPlanner.HUGE_TARGET_KCAL -> 3..16 // up to 4 portions (only bodies of about 200 kg or more)
        targets.kcal > MealPlanner.EXTREME_TARGET_KCAL -> 3..12 // up to 3 portions (very big, very active people)
        targets.kcal > VERY_HIGH_TARGET_KCAL -> 3..10 // up to 2½ portions
        targets.kcal > HIGH_TARGET_KCAL -> 3..8 // up to 2 portions
        else -> 3..6 // ¾ to 1½ portions
    }
    private val snackCounts = when {
        targets.kcal > MealPlanner.EXTREME_TARGET_KCAL -> 1..4
        targets.kcal > HIGH_TARGET_KCAL -> 1..3
        else -> 1..2
    }

    private val recentDays = ArrayDeque<Set<String>>()
    private val weeklyUses = mutableMapOf<String, Int>()
    private var currentWeek = 0

    fun mealsFor(dayIndex: Int, weekNumber: Int): DayMeals {
        if (weekNumber != currentWeek) {
            currentWeek = weekNumber
            weeklyUses.clear()
        }
        val random = Random(seed * 1_000_003 + dayIndex)
        val recent = recentDays.flatten().toSet()
        val options = MealSlot.entries.associateWith { candidates(it, recent, random) }

        // Look at a few shuffled options per meal; look wider only if the day can't be hit within ±5%.
        val chosen = bestDay(options, MAIN_CHOICES, SNACK_CHOICES).let { first ->
            if (kcalError(first) <= TOLERANCE) first else bestDay(options, WIDE_CHOICES, WIDE_CHOICES)
        }

        recentDays.addLast(chosen.map { it.meal.id }.toSet())
        while (recentDays.size > REPEAT_GAP_DAYS) recentDays.removeFirst()
        chosen.map { it.meal }
            .filter { it.slot == MealSlot.Lunch || it.slot == MealSlot.Dinner }
            .forEach { weeklyUses[it.id] = (weeklyUses[it.id] ?: 0) + 1 }

        return DayMeals(chosen)
    }

    private fun bestDay(options: Map<MealSlot, List<Meal>>, mainChoices: Int, snackChoices: Int): List<MealPortion> {
        val breakfasts = options.getValue(MealSlot.Breakfast).take(mainChoices)
        val lunches = options.getValue(MealSlot.Lunch).take(mainChoices)
        val dinners = options.getValue(MealSlot.Dinner).take(mainChoices)
        val snacks = options.getValue(MealSlot.Snack).take(snackChoices)
        val snackSets = snackCounts.flatMap { count -> snacks.combinations(count) }

        var best: Pair<Double, List<MealPortion>>? = null
        for ((bRank, breakfast) in breakfasts.withIndex()) {
            for ((lRank, lunch) in lunches.withIndex()) {
                for ((dRank, dinner) in dinners.withIndex()) {
                    for (snackSet in snackSets) {
                        // Display order: breakfast, lunch, evening snack, dinner, any other snacks.
                        val day = buildList {
                            add(breakfast)
                            add(lunch)
                            add(snackSet.first())
                            add(dinner)
                            addAll(snackSet.drop(1))
                        }
                        val portioned = fitPortions(day)
                        val variety = (bRank + lRank + dRank + snackSet.sumOf { snacks.indexOf(it) }) * 0.03
                        val score = score(portioned) + variety + snackSet.size * 0.02 + if (snackSet.size > 2) 0.05 else 0.0
                        if (best == null || score < best.first) best = score to portioned
                    }
                }
            }
        }
        return checkNotNull(best).second
    }

    private fun kcalError(items: List<MealPortion>): Double =
        abs(items.sumOf { it.kcal } - targets.kcal) / targets.kcal

    /** Meals allowed today, in a shuffled order. Rules are relaxed only if nothing is left. */
    private fun candidates(slot: MealSlot, recent: Set<String>, random: Random): List<Meal> {
        val pool = pools.getValue(slot)
        val limited = slot == MealSlot.Lunch || slot == MealSlot.Dinner
        fun weeklyOk(meal: Meal) = !limited || (weeklyUses[meal.id] ?: 0) < MAX_LUNCH_DINNER_PER_WEEK
        return pool.filter { it.id !in recent && weeklyOk(it) }
            .ifEmpty { pool.filter { weeklyOk(it) } }
            .ifEmpty { pool }
            .shuffled(random)
    }

    /** Scales every portion to hit the calorie target, then fine-tunes one quarter at a time. */
    private fun fitPortions(meals: List<Meal>): List<MealPortion> {
        val standard = meals.sumOf { it.kcal }.toDouble()
        val scale = targets.kcal / standard
        val quarters = meals.map { (4 * scale).roundToInt().coerceIn(portions) }.toMutableList()
        repeat(FINE_TUNE_STEPS) {
            val total = meals.indices.sumOf { meals[it].kcal * quarters[it] / 4.0 }
            val error = total - targets.kcal
            if (abs(error) <= targets.kcal * 0.02) return@repeat
            val step = if (error > 0) -1 else 1
            // Change the item that brings the total closest to the target.
            val index = meals.indices
                .filter { quarters[it] + step in portions }
                .minByOrNull { abs(error + step * meals[it].kcal / 4.0) }
                ?: return@repeat
            if (abs(error + step * meals[index].kcal / 4.0) < abs(error)) quarters[index] += step
        }
        return meals.mapIndexed { i, meal -> MealPortion(meal, quarters[i]) }
    }

    private fun score(items: List<MealPortion>): Double {
        val protein = items.sumOf { it.proteinG }
        val kcalError = kcalError(items)
        var score = kcalError * 4
        if (kcalError > TOLERANCE) score += 10 + kcalError * 10
        score += max(0.0, targets.proteinG - protein) / targets.proteinG * 4
        score += max(0.0, protein - targets.proteinG * 1.4) / targets.proteinG
        // Prefer normal portions; portions above 1½ only when really needed.
        score += items.sumOf { abs(it.quarters - 4) } * 0.01
        score += items.sumOf { max(0, it.quarters - 6) } * 0.02
        return score
    }

    companion object {
        const val TOLERANCE = 0.05
        const val HIGH_TARGET_KCAL = 2600
        const val VERY_HIGH_TARGET_KCAL = 3600
        const val MAX_LUNCH_DINNER_PER_WEEK = 2
        /** A meal eaten today is not offered again for the next 2 days. */
        const val REPEAT_GAP_DAYS = 2
        private const val MAIN_CHOICES = 4
        private const val SNACK_CHOICES = 4
        private const val WIDE_CHOICES = 7
        private const val FINE_TUNE_STEPS = 8
    }
}

/** All ways to choose [count] different items, keeping list order. */
private fun <T> List<T>.combinations(count: Int): List<List<T>> {
    if (count == 0) return listOf(emptyList())
    if (count > size) return emptyList()
    return indices.flatMap { i -> drop(i + 1).combinations(count - 1).map { listOf(this[i]) + it } }
}
