package io.github.mohtasimijaz.routinefitness.ui.screens

import java.util.Locale
import io.github.mohtasimijaz.routinefitness.domain.plan.NutritionCalculator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.log.WeightEntry
import io.github.mohtasimijaz.routinefitness.data.profile.ProfileLimits
import io.github.mohtasimijaz.routinefitness.data.profile.Units
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.RfTextField
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.OnboardingDraft
import io.github.mohtasimijaz.routinefitness.ui.plan.SectionTitle
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import io.github.mohtasimijaz.routinefitness.ui.components.RfAlertDialog

/** Weight over time: the setup weight first, then every logged weight. */
@Composable
fun WeightSection(profile: UserProfile, entries: List<WeightEntry>, onLog: (Double) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val unit = profile.weightUnit
    val points = buildList {
        if (entries.none { it.epochDay == profile.startDate.toEpochDay() }) {
            add(profile.startDate.toEpochDay() to profile.weightKg)
        }
        entries.forEach { add(it.epochDay to it.weightKg) }
    }.sortedBy { it.first }
    val latest = points.last().second
    val change = latest - points.first().second
    var logging by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(title = stringResource(R.string.weight_title))
        RfCard {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = weightText(latest, unit), style = EnglishTypography.headlineMedium, color = colors.ink)
                    Text(
                        text = if (points.size < 2) {
                            stringResource(R.string.weight_start_label)
                        } else {
                            stringResource(R.string.weight_change, signed(change, unit))
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                // Body Mass Index from the latest weight; plain number and a neutral note, no labels.
                val bmi = NutritionCalculator.bodyMassIndex(latest, profile.heightCm)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.weight_bmi, String.format(Locale.US, "%.1f", bmi)),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.ink,
                    )
                    Text(text = stringResource(R.string.weight_bmi_note), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                }
                if (points.size >= 2) {
                    val description = stringResource(R.string.weight_chart_description, weightText(points.first().second, unit), weightText(latest, unit))
                    WeightChart(points, Modifier.semantics { contentDescription = description })
                }
                OutlinedButton(
                    onClick = { logging = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.lineStrong),
                ) {
                    Text(stringResource(R.string.weight_log), style = MaterialTheme.typography.titleSmall, color = colors.primaryInk)
                }
            }
        }
    }

    if (logging) {
        LogWeightDialog(
            startKg = latest,
            unit = unit,
            onDismiss = { logging = false },
            onSave = { kg ->
                logging = false
                onLog(kg)
            },
        )
    }
}

@Composable
private fun WeightChart(points: List<Pair<Long, Double>>, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp),
    ) {
        val minX = points.first().first
        val maxX = points.last().first.coerceAtLeast(minX + 1)
        val minY = points.minOf { it.second } - 1
        val maxY = points.maxOf { it.second } + 1
        val pad = 8.dp.toPx()
        fun at(p: Pair<Long, Double>) = Offset(
            x = pad + (p.first - minX).toFloat() / (maxX - minX) * (size.width - 2 * pad),
            y = pad + ((maxY - p.second) / (maxY - minY)).toFloat() * (size.height - 2 * pad),
        )
        // Three faint guide lines.
        repeat(3) { i ->
            val y = pad + i * (size.height - 2 * pad) / 2
            drawLine(colors.line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        val path = Path().apply {
            points.forEachIndexed { i, p ->
                val o = at(p)
                if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
            }
        }
        drawPath(path, colors.primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        points.forEachIndexed { i, p ->
            val last = i == points.lastIndex
            drawCircle(colors.surface, radius = (if (last) 6 else 4).dp.toPx(), center = at(p))
            drawCircle(colors.primary, radius = (if (last) 4.5f else 2.5f).dp.toPx(), center = at(p))
        }
    }
}

@Composable
private fun LogWeightDialog(startKg: Double, unit: WeightUnit, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    var text by rememberSaveable {
        mutableStateOf(OnboardingDraft.formatOneDecimal(if (unit == WeightUnit.Kg) startKg else startKg * Units.LB_PER_KG))
    }
    val value = text.toDoubleOrNull()
    // Same limits as setup, in either unit.
    val kg = value?.let { ProfileLimits.weightKgOrNull(if (unit == WeightUnit.Kg) it else it / Units.LB_PER_KG) }
    val valid = kg != null
    RfAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.weight_log_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.weight_log_body), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                RfTextField(
                    value = text,
                    onValueChange = { text = OnboardingDraft.cleanNumberInput(it, allowDecimal = true, maxLength = 5) },
                    suffix = if (unit == WeightUnit.Kg) "kg" else "lb",
                    textStyle = EnglishTypography.titleMedium,
                    isError = !valid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { kg?.let(onSave) }, enabled = valid) {
                Text(stringResource(R.string.weight_save), color = if (valid) colors.primaryInk else colors.inkDisabled)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.weight_cancel), color = colors.inkSecondary) }
        },
        icon = { Icon(RfIcons.Progress, contentDescription = null, tint = colors.primary) },
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
    )
}

private fun weightText(kg: Double, unit: WeightUnit): String = when (unit) {
    WeightUnit.Kg -> OnboardingDraft.formatOneDecimal(kg) + " kg"
    WeightUnit.Lb -> OnboardingDraft.formatOneDecimal(kg * Units.LB_PER_KG) + " lb"
}

/** "−1.2 kg" / "+0.5 kg" (a real minus sign). */
private fun signed(kgChange: Double, unit: WeightUnit): String {
    val text = weightText(kotlin.math.abs(kgChange), unit)
    return when {
        kgChange < -0.05 -> "−$text"
        kgChange > 0.05 -> "+$text"
        else -> text
    }
}
