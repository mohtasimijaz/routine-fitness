package io.github.mohtasimijaz.routinefitness.ui.plan

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.library.MealSlot
import io.github.mohtasimijaz.routinefitness.data.library.Measure
import io.github.mohtasimijaz.routinefitness.data.library.Venue
import io.github.mohtasimijaz.routinefitness.domain.plan.DayType
import io.github.mohtasimijaz.routinefitness.domain.plan.PlannedExercise
import java.util.Locale

@StringRes fun DayType.labelRes(): Int = when (this) {
    DayType.FullBodyA -> R.string.day_full_body_a
    DayType.FullBodyB -> R.string.day_full_body_b
    DayType.FullBodyC -> R.string.day_full_body_c
    DayType.Upper -> R.string.day_upper
    DayType.Lower -> R.string.day_lower
    DayType.Push -> R.string.day_push
    DayType.Pull -> R.string.day_pull
    DayType.Legs -> R.string.day_legs
}

@StringRes fun Venue.labelRes(): Int = when (this) {
    Venue.Home -> R.string.place_home
    Venue.Gym -> R.string.place_gym
}

@StringRes fun MealSlot.labelRes(): Int = when (this) {
    MealSlot.Breakfast -> R.string.slot_breakfast
    MealSlot.Lunch -> R.string.slot_lunch
    MealSlot.Dinner -> R.string.slot_dinner
    MealSlot.Snack -> R.string.slot_snack
}

/** "3 × 10", "3 × 10 per side", "3 × 30 s", "10 min"; a single set drops the "1 ×": "30 s", "10 reps". */
@Composable
fun PlannedExercise.amountText(): String {
    val side = exercise.perSide
    return when {
        exercise.measure == Measure.Minutes -> stringResource(R.string.amount_minutes, target)
        sets == 1 && exercise.measure == Measure.Reps ->
            stringResource(if (side) R.string.amount_single_reps_side else R.string.amount_single_reps, target)
        sets == 1 ->
            stringResource(if (side) R.string.amount_single_seconds_side else R.string.amount_single_seconds, target)
        exercise.measure == Measure.Reps ->
            stringResource(if (side) R.string.amount_reps_side else R.string.amount_reps, sets, target)
        else -> stringResource(if (side) R.string.amount_seconds_side else R.string.amount_seconds, sets, target)
    }
}

/** Portion in quarters as a friendly fraction: 3 → "¾", 5 → "1¼", 8 → "2". */
fun portionText(quarters: Int): String {
    val whole = quarters / 4
    val fraction = when (quarters % 4) {
        1 -> "¼"
        2 -> "½"
        3 -> "¾"
        else -> ""
    }
    return if (whole == 0) fraction else "$whole$fraction"
}

/** "1,900" with Western digits in both languages. */
fun groupedNumber(value: Int): String = String.format(Locale.US, "%,d", value)
