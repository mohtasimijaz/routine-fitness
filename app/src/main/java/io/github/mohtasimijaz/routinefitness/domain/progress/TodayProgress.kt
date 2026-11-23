package io.github.mohtasimijaz.routinefitness.domain.progress

import io.github.mohtasimijaz.routinefitness.data.log.DayChecks
import io.github.mohtasimijaz.routinefitness.data.log.SetLog
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutSession
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanDay
import io.github.mohtasimijaz.routinefitness.domain.plan.Workout
import io.github.mohtasimijaz.routinefitness.domain.player.playerItems
import java.time.LocalDate

/** Finished workouts (one per day), as Progress and Today need them. */
fun List<WorkoutSession>.finishedWorkouts(): List<FinishedWorkout> = mapNotNull { session ->
    session.finishedAtMillis?.let {
        FinishedWorkout(
            date = LocalDate.ofEpochDay(session.epochDay),
            minutes = ((it - session.startedAtMillis) / 60_000).toInt().coerceAtLeast(1),
        )
    }
}.distinctBy { it.date }

/** The three rings on Today: workout sets, the daily walk, and meals eaten. */
data class DayRings(
    /** Sets actually done; null on a rest day. */
    val setsDone: Int?,
    val setsTotal: Int,
    /** The workout was finished (even if a set was skipped): its ring is full. */
    val workoutFinished: Boolean = false,
    val walkDone: Boolean,
    val mealsEaten: Int,
    val mealsTotal: Int,
) {
    val isRestDay: Boolean get() = setsDone == null

    /** A rest day's "workout" is the rest itself, so its ring counts as full. */
    val workoutFraction: Float
        get() = if (setsDone == null || setsTotal == 0 || workoutFinished) 1f else (setsDone.toFloat() / setsTotal).coerceIn(0f, 1f)
    val walkFraction: Float get() = if (walkDone) 1f else 0f
    val mealsFraction: Float get() = if (mealsTotal == 0) 1f else (mealsEaten.toFloat() / mealsTotal).coerceIn(0f, 1f)

    /** Everything planned for the day is done. */
    val isComplete: Boolean get() = workoutFraction >= 1f && walkDone && mealsEaten >= mealsTotal

    companion object {
        /**
         * @param session today's workout, if one was started.
         * @param sets the sets saved for that workout.
         */
        fun of(day: PlanDay, session: WorkoutSession?, sets: List<SetLog>, checks: DayChecks, mealsTotal: Int): DayRings {
            val workout = day.workout
            val total = workout?.let(::totalSets) ?: 0
            return DayRings(
                setsDone = workout?.let { setsDone(it, sets) },
                setsTotal = total,
                workoutFinished = workout != null && session?.finishedAtMillis != null,
                walkDone = checks.walkDone,
                mealsEaten = checks.mealsEaten.count { it in 0 until mealsTotal },
                mealsTotal = mealsTotal,
            )
        }

        /** Same count as the workout player: every set of every part (warm-up to stretches). */
        fun totalSets(workout: Workout): Int = playerItems(workout).sumOf { it.sets }

        /** Highest set saved for each exercise, never more than it has (like the player counts). */
        fun setsDone(workout: Workout, sets: List<SetLog>): Int {
            val bestByItem = sets.groupBy { it.itemIndex }.mapValues { (_, list) -> list.maxOf { it.setNumber } }
            return playerItems(workout).sumOf { item -> (bestByItem[item.index] ?: 0).coerceIn(0, item.sets) }
        }
    }
}

/** How each day of the current plan week is shown in the week strip. */
enum class DayMark { Done, Missed, Today, Upcoming, Rest }

object WeekStrip {

    fun marks(plan: FitnessPlan, today: LocalDate, doneDays: Set<LocalDate>): List<Pair<PlanDay, DayMark>> =
        plan.week(plan.currentWeek(today)).map { day ->
            day to when {
                day.workout != null && day.date in doneDays -> DayMark.Done
                day.date == today -> DayMark.Today
                day.workout == null -> DayMark.Rest
                day.date.isBefore(today) -> DayMark.Missed
                else -> DayMark.Upcoming
            }
        }
}

/** The encouraging line on the Today card. Chosen from what the user has actually done. */
enum class CoachLine { DoneToday, InProgress, RestDay, FirstWorkout, FinalWeek, Streak, KeepGoing, FreshStart }

object TodayCoach {

    /**
     * @param streak planned workouts done in a row (see [Progress.stats]).
     * @param workoutsDoneInPlan finished workouts in this plan so far.
     */
    fun line(
        plan: FitnessPlan,
        day: PlanDay,
        session: WorkoutSession?,
        streak: Int,
        workoutsDoneInPlan: Int,
    ): CoachLine = when {
        day.workout != null && session?.finishedAtMillis != null -> CoachLine.DoneToday
        day.workout != null && session != null -> CoachLine.InProgress
        day.workout == null -> CoachLine.RestDay
        workoutsDoneInPlan == 0 -> CoachLine.FirstWorkout
        plan.weekCount > 1 && day.weekNumber == plan.weekCount -> CoachLine.FinalWeek
        streak >= 2 -> CoachLine.Streak
        streak == 1 -> CoachLine.KeepGoing
        else -> CoachLine.FreshStart
    }
}
