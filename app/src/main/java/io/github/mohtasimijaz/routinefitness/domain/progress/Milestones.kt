package io.github.mohtasimijaz.routinefitness.domain.progress

import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import java.time.LocalDate

/**
 * Badges for real milestones. They are never saved: they are worked out from the finished
 * workouts each time, so a badge can't be shown for something that didn't happen.
 */
enum class Badge {
    /** First finished workout ever. */
    FirstWorkout,
    Workouts5,
    Workouts10,
    Workouts25,
    Workouts50,
    Workouts100,
    /** Every planned workout of one plan week done. */
    PerfectWeek,
    /** Half of this plan's workouts done. */
    HalfPlan,
    /** Every workout of this plan done. */
    FullPlan,
    ;

    /** For count badges: how many finished workouts it takes. */
    val workouts: Int?
        get() = when (this) {
            FirstWorkout -> 1
            Workouts5 -> 5
            Workouts10 -> 10
            Workouts25 -> 25
            Workouts50 -> 50
            Workouts100 -> 100
            else -> null
        }
}

/** What the finish screen celebrates, worked out from the workouts before and after this one. */
data class Celebration(
    /** False when nothing was done (no set finished), so the workout isn't saved or counted. */
    val counted: Boolean,
    /** Badges earned by this workout, most special first. */
    val newBadges: List<Badge>,
    /** Planned workouts done in a row, including this one. */
    val streak: Int,
    /** This workout made the longest streak of the plan so far. */
    val newBestStreak: Boolean,
    /** Finished workouts in total (all plans), including this one. */
    val totalWorkouts: Int,
    /** The next workout-count badge and how far along it is. */
    val nextBadge: Badge?,
)

object Milestones {

    /**
     * @param allDays days with a finished workout, any plan (for the count badges).
     * @param planDays days with a finished workout in this plan (for week and plan badges).
     */
    fun earned(plan: FitnessPlan, allDays: Set<LocalDate>, planDays: Set<LocalDate>): Set<Badge> {
        val count = allDays.size
        val workoutDays = plan.days.filter { it.workout != null }
        val done = workoutDays.count { it.date in planDays }
        val perfectWeek = (1..plan.weekCount).any { week ->
            val days = plan.week(week).filter { it.workout != null }
            days.isNotEmpty() && days.all { it.date in planDays }
        }
        return buildSet {
            Badge.entries.forEach { badge -> badge.workouts?.let { if (count >= it) add(badge) } }
            if (perfectWeek) add(Badge.PerfectWeek)
            if (workoutDays.isNotEmpty() && done * 2 >= workoutDays.size) add(Badge.HalfPlan)
            if (workoutDays.isNotEmpty() && done == workoutDays.size) add(Badge.FullPlan)
        }
    }

    /** Longest run of planned workouts done in a row, up to [today]. Rest days don't break it. */
    fun bestStreak(plan: FitnessPlan, planDays: Set<LocalDate>, today: LocalDate): Int {
        var best = 0
        var run = 0
        for (day in plan.days) {
            if (day.workout == null || day.date.isAfter(today)) continue
            if (day.date in planDays) {
                run++
                best = maxOf(best, run)
            } else if (day.date != today) {
                run = 0
            }
        }
        return best
    }

    /**
     * @param date the plan day of the workout just finished.
     * @param counted false when no set was done (then nothing is saved and nothing is celebrated).
     * @param allBefore / planBefore finished workout days before this workout (see [earned]).
     */
    fun celebrate(
        plan: FitnessPlan,
        date: LocalDate,
        counted: Boolean,
        allBefore: Set<LocalDate>,
        planBefore: Set<LocalDate>,
    ): Celebration {
        val allAfter = if (counted) allBefore + date else allBefore
        val planAfter = if (counted) planBefore + date else planBefore
        val earnedBefore = earned(plan, allBefore, planBefore)
        val newBadges = (earned(plan, allAfter, planAfter) - earnedBefore).sortedByDescending { RANK.indexOf(it) }
        val streak = Progress.stats(plan, emptyList(), date, planAfter.map { FinishedWorkout(it, 0) }).streak
        val bestBefore = bestStreak(plan, planBefore, date)
        return Celebration(
            counted = counted,
            newBadges = if (counted) newBadges else emptyList(),
            streak = if (counted) streak else 0,
            newBestStreak = counted && streak >= 2 && streak > bestBefore,
            totalWorkouts = allAfter.size,
            nextBadge = Badge.entries.firstOrNull { (it.workouts ?: 0) > allAfter.size },
        )
    }

    /** Which badge to show first when one workout earns several (rarest first). */
    private val RANK = listOf(
        Badge.FirstWorkout, Badge.Workouts5, Badge.PerfectWeek, Badge.Workouts10, Badge.HalfPlan,
        Badge.Workouts25, Badge.Workouts50, Badge.FullPlan, Badge.Workouts100,
    )
}
