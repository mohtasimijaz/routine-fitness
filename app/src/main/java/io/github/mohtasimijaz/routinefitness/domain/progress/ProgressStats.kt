package io.github.mohtasimijaz.routinefitness.domain.progress

import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import java.time.LocalDate

/** A finished workout, as the Progress screen needs it. */
data class FinishedWorkout(val date: LocalDate, val minutes: Int)

data class ProgressStats(
    val workoutsDone: Int,
    val minutesTrained: Int,
    /** Planned workout days done in a row, up to today. Rest days don't break it. */
    val streak: Int,
    val planWorkouts: Int,
    val planWorkoutsDone: Int,
    val weekWorkouts: Int,
    val weekWorkoutsDone: Int,
) {
    val planPercent: Int get() = if (planWorkouts == 0) 0 else planWorkoutsDone * 100 / planWorkouts
}

object Progress {

    fun stats(plan: FitnessPlan, finished: List<FinishedWorkout>, today: LocalDate): ProgressStats {
        val doneDays = finished.map { it.date }.toSet()
        val workoutDays = plan.days.filter { it.workout != null }

        // Walk back from today over planned workout days. Today only counts once it is done.
        var streak = 0
        for (day in workoutDays.filter { !it.date.isAfter(today) }.asReversed()) {
            if (day.date in doneDays) {
                streak++
            } else if (day.date != today) {
                break
            }
        }

        val week = plan.currentWeek(today)
        val weekDays = plan.week(week).filter { it.workout != null }
        return ProgressStats(
            workoutsDone = finished.size,
            minutesTrained = finished.sumOf { it.minutes },
            streak = streak,
            planWorkouts = workoutDays.size,
            planWorkoutsDone = workoutDays.count { it.date in doneDays },
            weekWorkouts = weekDays.size,
            weekWorkoutsDone = weekDays.count { it.date in doneDays },
        )
    }
}
