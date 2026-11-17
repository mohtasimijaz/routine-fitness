package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.profile.Goal

/**
 * A brisk walk every day, so the week reaches the WHO 2020 guideline for adults:
 * 150–300 minutes of moderate activity a week (strength training is counted separately).
 *  - Lose weight: 30 min a day (210 a week, nearer the top of the range), and the
 *    workout's cardio finisher counts toward that day's 30 minutes.
 *  - Build muscle / stay fit: 25 min a day (175 a week).
 */
object DailyWalk {

    fun minutes(goal: Goal, day: PlanDay): Int {
        val daily = if (goal == Goal.LoseWeight) LOSE_WEIGHT_DAILY else DEFAULT_DAILY
        val cardio = day.workout?.finisher?.target ?: 0
        return (daily - cardio).coerceAtLeast(MINIMUM)
    }

    const val LOSE_WEIGHT_DAILY = 30
    const val DEFAULT_DAILY = 25
    private const val MINIMUM = 10
}
