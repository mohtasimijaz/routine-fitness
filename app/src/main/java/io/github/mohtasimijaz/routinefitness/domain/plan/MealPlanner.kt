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
 * Picks each day's meals and portion sizes (the approved diet rules):
 * breakfast, lunch, dinner and 1–2 snacks; only meals that fit the diet type
 * and food style; no meal again within 3 days; the same lunch or dinner at
 * most twice a week; portions chosen to land within ±5% of the calorie target.
 *
 * Call [mealsFor] for each day in order, because it remembers recent meals.
 */
internal class MealPlanner(
    profile: UserProfile,
    private val targets: NutritionTargets,
    private val seed: Long,
) {
    private val pools: Map<MealSlot, List<Meal>> = MealSlot.entries.associateWith { slot ->
        MealLibrary.all.filter { it.slot == slot && it.fits(profile.dietType) && it.fits(profile.foodStyle) }
    }

    /** High targets (big, active people) may need bigger portions and a 3rd snack. */
    private val portions = when {
        targets.kcal > HUGE_TARGET_KCAL -> 3..16 // up to 4 portions (only bodies of about 200 kg or more)
        targets.kcal > EXTREME_TARGET_KCAL -> 3..12 // up to 3 portions (very big, very active people)
        targets.kcal > VERY_HIGH_TARGET_KCAL -> 3..10 // up to 2½ portions
        targets.kcal > HIGH_TARGET_KCAL -> 3..8 // up to 2 portions
        else -> 3..6 // ¾ to 1½ portions
    }
    private val snackCounts = when {
        targets.kcal > EXTREME_TARGET_KCAL -> 1..4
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

    /**
     * Tries every combination of the first few options and keeps the best-scoring day.
     * This runs hundreds of times per day of the plan, so it works on plain number arrays
     * (no lists or objects per try), which keeps building a whole plan well under a second.
     */
    private fun bestDay(options: Map<MealSlot, List<Meal>>, mainChoices: Int, snackChoices: Int): List<MealPortion> {
        val breakfasts = options.getValue(MealSlot.Breakfast).take(mainChoices)
        val lunches = options.getValue(MealSlot.Lunch).take(mainChoices)
        val dinners = options.getValue(MealSlot.Dinner).take(mainChoices)
        val snacks = options.getValue(MealSlot.Snack).take(snackChoices)
        val snackSets: List<IntArray> = snackCounts.flatMap { count -> snacks.indices.toList().combinations(count) }
            .map { it.toIntArray() }
        val snackRanks = IntArray(snackSets.size) { snackSets[it].sum() }

        val target = targets.kcal
        val lowQ = portions.first
        val highQ = portions.last
        val kcal = IntArray(MAX_ITEMS)
        val protein = IntArray(MAX_ITEMS)
        val q = IntArray(MAX_ITEMS)
        val bestQ = IntArray(MAX_ITEMS)
        var bestScore = Double.MAX_VALUE
        var bestB = -1
        var bestL = -1
        var bestD = -1
        var bestSet = -1

        for (b in breakfasts.indices) {
            for (l in lunches.indices) {
                for (d in dinners.indices) {
                    for ((setIndex, set) in snackSets.withIndex()) {
                        // Every part of the score is zero or more, so a day can never score below its
                        // variety and snack terms. Skip days that can't beat the best one found so far
                        // (this gives exactly the same choice, just much faster).
                        val variety = (b + l + d + snackRanks[setIndex]) * 0.03
                        val extra = set.size * 0.02
                        val manySnacks = if (set.size > 2) 0.05 else 0.0
                        if (bestSet >= 0 && 0.0 + variety + extra + manySnacks >= bestScore) continue

                        // Display order: breakfast, lunch, evening snack, dinner, any other snacks.
                        val n = 3 + set.size
                        kcal[0] = breakfasts[b].kcal
                        protein[0] = breakfasts[b].proteinG
                        kcal[1] = lunches[l].kcal
                        protein[1] = lunches[l].proteinG
                        kcal[2] = snacks[set[0]].kcal
                        protein[2] = snacks[set[0]].proteinG
                        kcal[3] = dinners[d].kcal
                        protein[3] = dinners[d].proteinG
                        for (s in 1 until set.size) {
                            kcal[3 + s] = snacks[set[s]].kcal
                            protein[3 + s] = snacks[set[s]].proteinG
                        }

                        // Portions: scale every item to the calorie target, then fine-tune one quarter at a time,
                        // changing the item that brings the total closest to the target.
                        var standard = 0
                        for (i in 0 until n) standard += kcal[i]
                        val scale = target / standard.toDouble()
                        for (i in 0 until n) q[i] = (4 * scale).roundToInt().coerceIn(lowQ, highQ)
                        for (step in 0 until FINE_TUNE_STEPS) {
                            var total = 0.0
                            for (i in 0 until n) total += kcal[i] * q[i] / 4.0
                            val error = total - target
                            if (abs(error) <= target * 0.02) continue
                            val dir = if (error > 0) -1 else 1
                            var index = -1
                            var closest = 0.0
                            for (i in 0 until n) {
                                if (q[i] + dir !in lowQ..highQ) continue
                                val after = abs(error + dir * kcal[i] / 4.0)
                                if (index < 0 || after < closest) {
                                    index = i
                                    closest = after
                                }
                            }
                            if (index < 0) continue
                            if (abs(error + dir * kcal[index] / 4.0) < abs(error)) q[index] += dir
                        }

                        // Score: calories within ±5%, enough protein (not far too much),
                        // and normal portions (above 1½ only when really needed). Lower is better.
                        var proteinSum = 0.0
                        var kcalSum = 0.0
                        var offStandard = 0
                        var aboveOneAndHalf = 0
                        for (i in 0 until n) {
                            proteinSum += protein[i] * q[i] / 4.0
                            kcalSum += kcal[i] * q[i] / 4.0
                            offStandard += abs(q[i] - 4)
                            aboveOneAndHalf += max(0, q[i] - 6)
                        }
                        val kcalError = abs(kcalSum - target) / target
                        var score = kcalError * 4
                        if (kcalError > TOLERANCE) score += 10 + kcalError * 10
                        score += max(0.0, targets.proteinG - proteinSum) / targets.proteinG * 4
                        score += max(0.0, proteinSum - targets.proteinG * 1.4) / targets.proteinG
                        score += offStandard * 0.01
                        score += aboveOneAndHalf * 0.02

                        val total = score + variety + extra + manySnacks
                        if (bestSet < 0 || total < bestScore) {
                            bestScore = total
                            bestB = b
                            bestL = l
                            bestD = d
                            bestSet = setIndex
                            q.copyInto(bestQ, 0, 0, n)
                        }
                    }
                }
            }
        }

        val set = snackSets[bestSet]
        val meals = buildList {
            add(breakfasts[bestB])
            add(lunches[bestL])
            add(snacks[set[0]])
            add(dinners[bestD])
            for (s in 1 until set.size) add(snacks[set[s]])
        }
        return meals.mapIndexed { i, meal -> MealPortion(meal, bestQ[i]) }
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

    companion object {
        const val TOLERANCE = 0.05
        const val HIGH_TARGET_KCAL = 2600
        const val VERY_HIGH_TARGET_KCAL = 3600
        /** Above this (e.g. a 2.3 m, 250 kg man), the day needs up to 3 portions and a 4th snack. */
        const val EXTREME_TARGET_KCAL = 4500
        /** Above this, up to 4 portions per meal. */
        const val HUGE_TARGET_KCAL = 6000
        const val MAX_LUNCH_DINNER_PER_WEEK = 2
        /** A meal eaten today is not offered again for the next 2 days. */
        const val REPEAT_GAP_DAYS = 2
        private const val MAIN_CHOICES = 4
        private const val SNACK_CHOICES = 4
        private const val WIDE_CHOICES = 7
        private const val FINE_TUNE_STEPS = 8
        /** Breakfast, lunch, dinner and up to 4 snacks. */
        private const val MAX_ITEMS = 7
    }
}

/** All ways to choose [count] different items, keeping list order. */
private fun <T> List<T>.combinations(count: Int): List<List<T>> {
    if (count == 0) return listOf(emptyList())
    if (count > size) return emptyList()
    return indices.flatMap { i -> drop(i + 1).combinations(count - 1).map { listOf(this[i]) + it } }
}
