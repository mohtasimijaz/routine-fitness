package io.github.mohtasimijaz.routinefitness.ui.plan

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.domain.progress.Badge
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons

/** Badge name, e.g. "5 workouts". */
@StringRes
internal fun Badge.titleRes(): Int = when (this) {
    Badge.FirstWorkout -> R.string.badge_first_title
    Badge.Workouts5 -> R.string.badge_5_title
    Badge.Workouts10 -> R.string.badge_10_title
    Badge.Workouts25 -> R.string.badge_25_title
    Badge.Workouts50 -> R.string.badge_50_title
    Badge.Workouts100 -> R.string.badge_100_title
    Badge.PerfectWeek -> R.string.badge_week_title
    Badge.HalfPlan -> R.string.badge_half_title
    Badge.FullPlan -> R.string.badge_full_title
}

/** One encouraging line for an earned badge. */
@StringRes
internal fun Badge.lineRes(): Int = when (this) {
    Badge.FirstWorkout -> R.string.badge_first_line
    Badge.Workouts5 -> R.string.badge_5_line
    Badge.Workouts10 -> R.string.badge_10_line
    Badge.Workouts25 -> R.string.badge_25_line
    Badge.Workouts50 -> R.string.badge_50_line
    Badge.Workouts100 -> R.string.badge_100_line
    Badge.PerfectWeek -> R.string.badge_week_line
    Badge.HalfPlan -> R.string.badge_half_line
    Badge.FullPlan -> R.string.badge_full_line
}

/** How to earn a badge that is still locked. */
@StringRes
internal fun Badge.howRes(): Int = when (this) {
    Badge.FirstWorkout -> R.string.badge_first_how
    Badge.Workouts5, Badge.Workouts10, Badge.Workouts25, Badge.Workouts50, Badge.Workouts100 -> R.string.badge_count_how
    Badge.PerfectWeek -> R.string.badge_week_how
    Badge.HalfPlan -> R.string.badge_half_how
    Badge.FullPlan -> R.string.badge_full_how
}

/** Medal picture: workout counts get a medal, the week a calendar, the plan badges a trend and a tick. */
internal fun Badge.icon(): ImageVector = when (this) {
    Badge.PerfectWeek -> RfIcons.Plan
    Badge.HalfPlan -> RfIcons.Progress
    Badge.FullPlan -> RfIcons.Check
    else -> RfIcons.Award
}
