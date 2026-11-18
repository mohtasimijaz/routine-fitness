package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.library.Exercise
import io.github.mohtasimijaz.routinefitness.data.library.Meal
import io.github.mohtasimijaz.routinefitness.data.library.Measure
import io.github.mohtasimijaz.routinefitness.data.library.Venue
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Name shown for each week of the plan. */
enum class WeekPhase { Foundation, Build, Peak, Recovery }

/** The kinds of training day in the approved weekly splits. */
/**
 * The kind of training day. [key] is saved with every workout, so never change it.
 * (The release build shortens internal names like "Push", so saving `name` would break
 * the history after an update. The keys equal the old names, so older saved workouts still match.)
 */
enum class DayType(val key: String) {
    FullBodyA("FullBodyA"),
    FullBodyB("FullBodyB"),
    FullBodyC("FullBodyC"),
    Upper("Upper"),
    Lower("Lower"),
    Push("Push"),
    Pull("Pull"),
    Legs("Legs");

    companion object {
        fun fromKey(key: String?): DayType? = entries.firstOrNull { it.key == key }
    }
}

/**
 * One exercise with its amount for a particular day.
 * [target] is reps, seconds or minutes, depending on [Exercise.measure]
 * (per side when [Exercise.perSide]).
 */
data class PlannedExercise(
    val exercise: Exercise,
    val sets: Int,
    val target: Int,
    val restSeconds: Int,
    /** First week of a new block: suggest a little more weight. */
    val tryMoreWeight: Boolean = false,
) {
    /** Rough time for this exercise including rest, in seconds. */
    val estimatedSeconds: Int
        get() {
            val sides = if (exercise.perSide) 2 else 1
            val workSeconds = when (exercise.measure) {
                Measure.Reps -> target * SECONDS_PER_REP * sides
                Measure.Seconds -> target * sides
                Measure.Minutes -> target * 60
            }
            return sets * workSeconds + (sets - 1).coerceAtLeast(0) * restSeconds
        }

    private companion object {
        const val SECONDS_PER_REP = 3
    }
}

data class Workout(
    val dayType: DayType,
    val venue: Venue,
    val warmUp: List<PlannedExercise>,
    val main: List<PlannedExercise>,
    /** Cardio finisher (lose-weight goal only). */
    val finisher: PlannedExercise?,
    val stretches: List<PlannedExercise>,
) {
    val allExercises: List<PlannedExercise> get() = warmUp + main + listOfNotNull(finisher) + stretches

    /** Whole session, rounded to 5 minutes. Includes ~1 minute to move between exercises. */
    val estimatedMinutes: Int
        get() {
            val seconds = allExercises.sumOf { it.estimatedSeconds } + main.size * 60
            return ((seconds / 60.0) / 5).roundToInt().coerceAtLeast(1) * 5
        }
}

/** A meal with its portion size, in quarters (4 = one standard portion). */
data class MealPortion(val meal: Meal, val quarters: Int) {
    val kcal: Double get() = meal.kcal * quarters / 4.0
    val proteinG: Double get() = meal.proteinG * quarters / 4.0
    val carbsG: Double get() = meal.carbsG * quarters / 4.0
    val fatG: Double get() = meal.fatG * quarters / 4.0
}

data class DayMeals(val items: List<MealPortion>) {
    val kcal: Int get() = items.sumOf { it.kcal }.roundToInt()
    val proteinG: Int get() = items.sumOf { it.proteinG }.roundToInt()
    val carbsG: Int get() = items.sumOf { it.carbsG }.roundToInt()
    val fatG: Int get() = items.sumOf { it.fatG }.roundToInt()
}

data class PlanDay(
    val date: LocalDate,
    /** 1-based week of the plan. */
    val weekNumber: Int,
    /** Null on rest days. */
    val workout: Workout?,
    val meals: DayMeals,
)

/** Everything the app plans for the user, from the first to the last day. */
data class FitnessPlan(
    val profile: UserProfile,
    val targets: NutritionTargets,
    /** Day types in training order for one week (e.g. Full body A, B, C). */
    val split: List<DayType>,
    val days: List<PlanDay>,
) {
    val startDate: LocalDate get() = profile.startDate
    val endDate: LocalDate get() = profile.endDate
    val weekCount: Int get() = profile.planWeeks

    /** Position of [date] in the plan: 0 on the first day; negative before, ≥ days.size after. */
    fun dayIndex(date: LocalDate): Int = ChronoUnit.DAYS.between(startDate, date).toInt()

    fun day(date: LocalDate): PlanDay? = days.getOrNull(dayIndex(date))

    fun week(number: Int): List<PlanDay> = days.filter { it.weekNumber == number }

    fun isRecoveryWeek(number: Int): Boolean = Progression.isRecoveryWeek(number, weekCount)

    val recoveryWeeks: List<Int> get() = (1..weekCount).filter(::isRecoveryWeek)

    /** Foundation (first block), Build (middle), Peak (last block of plans of 8+ weeks), Recovery. */
    fun phase(week: Int): WeekPhase {
        val block = Progression.blockIndex(week)
        return when {
            isRecoveryWeek(week) -> WeekPhase.Recovery
            block == 0 -> WeekPhase.Foundation
            weekCount >= 8 && block == Progression.blockIndex(weekCount) -> WeekPhase.Peak
            else -> WeekPhase.Build
        }
    }

    fun isFinished(today: LocalDate): Boolean = today.isAfter(endDate)

    /** Days left including today (the last day counts as 1). */
    fun daysToGo(today: LocalDate): Int = when {
        today.isBefore(startDate) -> days.size
        isFinished(today) -> 0
        else -> days.size - dayIndex(today)
    }

    /** The plan week [today] falls in, kept within 1..weekCount. */
    fun currentWeek(today: LocalDate): Int = (dayIndex(today) / 7 + 1).coerceIn(1, weekCount)

    /** First workout after [date], if any. */
    fun nextWorkoutAfter(date: LocalDate): PlanDay? =
        days.drop((dayIndex(date) + 1).coerceAtLeast(0)).firstOrNull { it.workout != null }
}
