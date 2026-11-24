package io.github.mohtasimijaz.routinefitness.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.log.WeightEntry
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.progress.CalorieCheck
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.RfPrimaryButton
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.onboarding.planDate
import io.github.mohtasimijaz.routinefitness.ui.plan.groupedNumber
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.LocalDate
import java.util.Locale

/**
 * Compares the calorie target with the weight trend and, when weight is moving too slowly
 * or too fast for the goal, offers a small change. The user decides; nothing changes on its own.
 */
@Composable
fun CalorieCheckCard(plan: FitnessPlan, weights: List<WeightEntry>, onApply: (Int) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val profile = plan.profile
    val target = plan.targets.kcal
    val result = CalorieCheck.evaluate(profile, weights, LocalDate.now())

    RfCard {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = stringResource(R.string.calorie_check_title), style = MaterialTheme.typography.titleSmall, color = colors.ink)
            Text(
                text = stringResource(R.string.calorie_check_target, groupedNumber(target)),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
            )
            if (profile.calorieAdjustmentKcal != 0) {
                Text(
                    text = stringResource(R.string.calorie_check_adjusted, signedKcal(profile.calorieAdjustmentKcal)),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
            val body = when (result) {
                is CalorieCheck.NeedMoreData ->
                    stringResource(R.string.calorie_check_need_data, result.readyOn.planDate(locale))
                is CalorieCheck.OnTrack ->
                    stringResource(R.string.calorie_check_on_track, percent(result.weeklyPercent), range(result.aim))
                is CalorieCheck.Adjust ->
                    stringResource(R.string.calorie_check_adjust, percent(result.weeklyPercent), range(result.aim))
                is CalorieCheck.AtSafeLimit ->
                    stringResource(R.string.calorie_check_safe_limit, percent(result.weeklyPercent), range(result.aim))
                is CalorieCheck.BelowHealthyRange ->
                    stringResource(R.string.calorie_check_below_healthy, String.format(Locale.US, "%.1f", result.bodyMassIndex))
            }
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
            if (result is CalorieCheck.Adjust) {
                RfPrimaryButton(
                    text = stringResource(R.string.calorie_check_apply, groupedNumber(target + result.changeKcal)),
                    onClick = { onApply(result.changeKcal) },
                )
            }
        }
    }
}

private fun percent(value: Double): String = String.format(Locale.US, "%+.1f%%", value).replace("-", "−")

private fun range(aim: ClosedFloatingPointRange<Double>): String =
    String.format(Locale.US, "%+.2f%% … %+.2f%%", aim.start, aim.endInclusive).replace("-", "−")

private fun signedKcal(value: Int): String = (if (value > 0) "+" else "−") + groupedNumber(kotlin.math.abs(value))
