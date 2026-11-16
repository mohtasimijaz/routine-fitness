package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import java.util.Locale

/**
 * Turns the setup answers into the full plan.
 * The same answers always give the same plan, so it can be rebuilt at any time.
 */
object PlanGenerator {

    fun generate(profile: UserProfile): FitnessPlan {
        val targets = NutritionCalculator.targets(profile)
        val seed = stableSeed(profile)
        val workouts = WorkoutPlanner(profile, seed)
        val meals = MealPlanner(profile, targets, seed)
        val trainingOrder = profile.trainingDays.sorted()

        val days = (0 until profile.planWeeks * 7).map { dayIndex ->
            val date = profile.startDate.plusDays(dayIndex.toLong())
            val week = dayIndex / 7 + 1
            val trainingIndex = trainingOrder.indexOf(date.dayOfWeek)
            PlanDay(
                date = date,
                weekNumber = week,
                workout = if (trainingIndex >= 0) workouts.workout(trainingIndex, week) else null,
                meals = meals.mealsFor(dayIndex, week),
            )
        }
        return FitnessPlan(profile, targets, workouts.split, days)
    }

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
