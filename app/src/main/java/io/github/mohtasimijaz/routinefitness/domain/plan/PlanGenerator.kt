package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.library.MealLibrary
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import java.util.Locale

/**
 * Turns the setup answers into the full plan.
 * The same answers always give the same plan, so it can be rebuilt at any time.
 */
object PlanGenerator {

    /**
     * [savedMeals]: the meal days saved from an earlier build of this same plan (see [mealsKey]).
     * Choosing meals is the slow part, so reusing them makes opening the app instant.
     */
    fun generate(profile: UserProfile, savedMeals: List<DayMeals>? = null): FitnessPlan {
        val targets = NutritionCalculator.targets(profile)
        val seed = stableSeed(profile)
        val workouts = WorkoutPlanner(profile, seed)
        val dayCount = profile.planWeeks * 7
        val reuse = savedMeals?.takeIf { it.size == dayCount }
        val meals = if (reuse == null) MealPlanner(profile, targets, seed) else null
        val trainingOrder = profile.trainingDays.sorted()

        val days = (0 until dayCount).map { dayIndex ->
            val date = profile.startDate.plusDays(dayIndex.toLong())
            val week = dayIndex / 7 + 1
            val trainingIndex = trainingOrder.indexOf(date.dayOfWeek)
            PlanDay(
                date = date,
                weekNumber = week,
                workout = if (trainingIndex >= 0) workouts.workout(trainingIndex, week) else null,
                meals = reuse?.get(dayIndex) ?: checkNotNull(meals).mealsFor(dayIndex, week),
            )
        }
        return FitnessPlan(profile, targets, workouts.split, days)
    }

    /**
     * Identifies one exact set of meal days: the answers that shape the plan, the meal list
     * and the meal rules. Bump [MEAL_RULES_VERSION] whenever MealPlanner's choices change.
     */
    fun mealsKey(profile: UserProfile): String =
        "v$MEAL_RULES_VERSION|${stableSeed(profile)}|${profile.planWeeks}|${NutritionCalculator.targets(profile).kcal}|${mealListHash}"

    /** Changes whenever any meal (calories, protein, diet, style…) changes in an app update. */
    internal val mealListHash: Int by lazy { mealListFingerprint().hashCode() }

    /**
     * Only values that stay the same between builds: ids, numbers and enum positions.
     * (Not `Meal.toString()`: the release build shortens enum names and renumbers resources.)
     */
    internal fun mealListFingerprint(): String = MealLibrary.all.joinToString("|") { m ->
        listOf(m.id, m.slot.ordinal, m.cuisine.ordinal, m.kind.ordinal, m.kcal, m.proteinG, m.carbsG, m.fatG).joinToString(",")
    }

    private const val MEAL_RULES_VERSION = 1

    /**
     * A fixed number made from the answers that shape the plan (not the name or reminder),
     * used to make the "random" choices repeatable.
     */
    internal fun stableSeed(profile: UserProfile): Long {
        val text = listOf(
            profile.sex.key,
            profile.ageYears.toString(),
            String.format(Locale.ROOT, "%.1f", profile.heightCm),
            String.format(Locale.ROOT, "%.1f", profile.weightKg),
            profile.goal.key,
            profile.level.key,
            profile.place.key,
            profile.equipment.map { it.key }.sorted().joinToString(","),
            profile.trainingDays.map { it.value }.sorted().joinToString(","),
            profile.dietType.key,
            profile.foodStyle.key,
            profile.planWeeks.toString(),
            profile.startDate.toString(),
        ).joinToString("|")
        // FNV-1a, 64-bit.
        var hash = -0x340d631b7bdddcdbL
        for (char in text) {
            hash = hash xor char.code.toLong()
            hash *= 0x100000001b3L
        }
        return hash
    }
}
