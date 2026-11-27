package io.github.mohtasimijaz.routinefitness.ui.screens

import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import io.github.mohtasimijaz.routinefitness.domain.progress.BodyMassIndexRange
import io.github.mohtasimijaz.routinefitness.i18n.keepLeftToRight
import io.github.mohtasimijaz.routinefitness.domain.progress.WeightProgress
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.plan.Pill
import java.time.LocalDate
import java.time.format.DateTimeFormatter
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

/**
 * Weight: the plan's starting weight next to the latest weigh-in, the change and what it means
 * for the goal, a chart, and the Body Mass Index with the healthy range.
 */
@Composable
fun WeightSection(profile: UserProfile, entries: List<WeightEntry>, onLog: (Double) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val unit = profile.weightUnit
    val locale = currentLocale()
    val progress = WeightProgress.of(profile, entries)
    var logging by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(title = stringResource(R.string.weight_title))
        RfCard {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Start and latest, side by side.
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                    WeightTile(
                        label = stringResource(R.string.weight_start_tile),
                        date = shortDate(progress.startEpochDay, locale),
                        value = weightText(progress.startKg, unit),
                        highlighted = false,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    WeightTile(
                        label = stringResource(R.string.weight_latest_tile),
                        date = progress.latestEpochDay?.let { shortDate(it, locale) } ?: stringResource(R.string.weight_latest_empty),
                        value = progress.latestKg?.let { weightText(it, unit) } ?: "–",
                        highlighted = progress.latestKg != null,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                WeightChange(progress, profile, unit)
                if (progress.points.size >= 2) {
                    val description = stringResource(
                        R.string.weight_chart_description,
                        weightText(progress.startKg, unit),
                        weightText(progress.currentKg, unit),
                    )
                    WeightChart(progress.points, Modifier.semantics { contentDescription = description })
                }
                HorizontalDivider(color = colors.line)
                BodyMassIndexBlock(NutritionCalculator.bodyMassIndex(progress.currentKg, profile.heightCm))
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
            startKg = progress.currentKg,
            unit = unit,
            onDismiss = { logging = false },
            onSave = { kg ->
                logging = false
                onLog(kg)
            },
        )
    }
}

/** One weight with its label and date ("Start", "Wed, 18 Nov", "50.0 kg"). */
@Composable
private fun WeightTile(label: String, date: String, value: String, highlighted: Boolean, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (highlighted) colors.primarySoft else colors.surfaceAlt)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (highlighted) colors.primaryInk else colors.inkSecondary)
        Text(date, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        Text(value, style = EnglishTypography.headlineSmall, color = colors.ink, modifier = Modifier.padding(top = 4.dp))
    }
}

/** The change since the start and what it means for the person's goal, in friendly words. */
@Composable
private fun WeightChange(progress: WeightProgress, profile: UserProfile, unit: WeightUnit) {
    val colors = RoutineFitnessTheme.colors
    val change = progress.changeKg
    val days = progress.days
    if (change == null || days == null) {
        Text(stringResource(R.string.weight_msg_none), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        return
    }
    val aim = WeightProgress.aim(profile)
    // Underweight at the start: the plan helps them gain towards a healthy weight (not only muscle).
    val underweight = NutritionCalculator.isUnderweight(profile)
    val direction = WeightProgress.direction(aim, change)
    val amount = weightText(kotlin.math.abs(change), unit)
    val message = when (direction) {
        WeightProgress.Direction.Same -> stringResource(R.string.weight_msg_same)
        WeightProgress.Direction.TowardsGoal -> when (aim) {
            WeightProgress.Aim.Lose -> stringResource(R.string.weight_msg_lose_towards, amount)
            WeightProgress.Aim.Gain -> stringResource(if (underweight) R.string.weight_msg_healthy_towards else R.string.weight_msg_gain_towards, amount)
            WeightProgress.Aim.Steady -> stringResource(R.string.weight_msg_steady_towards)
        }
        WeightProgress.Direction.AwayFromGoal -> when (aim) {
            WeightProgress.Aim.Lose -> stringResource(R.string.weight_msg_lose_away, amount)
            WeightProgress.Aim.Gain -> stringResource(if (underweight) R.string.weight_msg_healthy_away else R.string.weight_msg_gain_away, amount)
            WeightProgress.Aim.Steady -> stringResource(R.string.weight_msg_steady_away)
        }
    }
    val (chipBackground, chipContent) = when (direction) {
        WeightProgress.Direction.TowardsGoal -> colors.primarySoft to colors.primaryInk
        WeightProgress.Direction.AwayFromGoal -> colors.energySoft to colors.energyInk
        WeightProgress.Direction.Same -> colors.surfaceAlt to colors.inkSecondary
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill(text = signed(change, unit), background = chipBackground, content = chipContent, style = EnglishTypography.labelLarge)
            Text(
                text = pluralStringResource(R.plurals.weight_change_days, days.toInt(), days.toInt()),
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary,
            )
        }
        Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
        if (days < WeightProgress.EARLY_DAYS) {
            Text(
                stringResource(R.string.weight_early_note),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }
    }
}

/** Body Mass Index with a scale showing the healthy range and where the person is. Neutral words only. */
@Composable
private fun BodyMassIndexBlock(bmi: Double) {
    val colors = RoutineFitnessTheme.colors
    val one = { v: Double -> String.format(Locale.US, "%.1f", v) }
    val position = when (BodyMassIndexRange.position(bmi)) {
        BodyMassIndexRange.Position.Below -> stringResource(R.string.weight_bmi_below)
        BodyMassIndexRange.Position.Healthy -> stringResource(R.string.weight_bmi_in)
        BodyMassIndexRange.Position.Above -> stringResource(R.string.weight_bmi_above)
    }
    val range = stringResource(R.string.weight_bmi_range, one(BodyMassIndexRange.HEALTHY_MIN), one(BodyMassIndexRange.HEALTHY_MAX))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.weight_bmi, one(bmi)), style = MaterialTheme.typography.labelLarge, color = colors.ink)
        BodyMassIndexScale(bmi, Modifier.semantics { contentDescription = "$range $position" })
        Text("$range $position", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
        Text(
            stringResource(R.string.weight_bmi_note) + " " +
                stringResource(R.string.weight_bmi_south_asian, String.format(Locale.US, "%.0f", BodyMassIndexRange.SOUTH_ASIAN_RISK_FROM)),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary,
        )
    }
}

/** A bar from 15 to 35 (below / healthy / above) with a dot for the person. Numbers read left to right. */
@Composable
private fun BodyMassIndexScale(bmi: Double, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    val measurer = rememberTextMeasurer()
    val labelStyle = EnglishTypography.labelSmall.copy(color = colors.inkSecondary)
    val low = 15.0
    val high = 35.0
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(modifier = modifier.fillMaxWidth().height(40.dp)) {
            val barTop = 8.dp.toPx()
            val barHeight = 10.dp.toPx()
            val dot = 8.dp.toPx()
            val left = dot
            val width = size.width - 2 * dot
            fun x(v: Double) = left + ((v.coerceIn(low, high) - low) / (high - low)).toFloat() * width
            val radius = CornerRadius(barHeight / 2)
            val healthyStart = x(BodyMassIndexRange.HEALTHY_MIN)
            val healthyEnd = x(BodyMassIndexRange.HEALTHY_MAX)
            // Above the range (whole bar first), below the range, then the healthy part on top.
            drawRoundRect(colors.energySoft, Offset(left, barTop), Size(width, barHeight), radius)
            drawRoundRect(colors.walkSoft, Offset(left, barTop), Size(healthyStart - left + barHeight, barHeight), radius)
            drawRect(colors.primary, Offset(healthyStart, barTop), Size(healthyEnd - healthyStart, barHeight))
            // The person's dot.
            val centre = Offset(x(bmi), barTop + barHeight / 2)
            drawCircle(colors.surface, radius = dot, center = centre)
            drawCircle(colors.ink, radius = dot - 2.5.dp.toPx(), center = centre)
            // Range numbers under the edges of the healthy part.
            listOf(BodyMassIndexRange.HEALTHY_MIN, BodyMassIndexRange.HEALTHY_MAX).forEach { v ->
                val layout = measurer.measure(String.format(Locale.US, "%.1f", v), labelStyle)
                drawText(layout, topLeft = Offset(x(v) - layout.size.width / 2f, barTop + barHeight + 4.dp.toPx()))
            }
        }
    }
}

private fun shortDate(epochDay: Long, locale: Locale): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern(if (locale.language == "ur") "EEEE، d MMMM" else "EEE, d MMM", locale))

@Composable
private fun WeightChart(points: List<Pair<Long, Double>>, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    // Draws in from left to right once when the screen opens (not again on every update).
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing)) }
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
        clipRect(right = size.width * reveal.value) {
            // Soft fill under the line, then the line itself.
            val area = Path().apply {
                addPath(path)
                lineTo(at(points.last()).x, size.height)
                lineTo(at(points.first()).x, size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(colors.primary.copy(alpha = 0.18f), colors.primary.copy(alpha = 0f))))
            drawPath(path, colors.primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Earlier weigh-ins are small and faded; the latest one stands out.
            points.forEachIndexed { i, p ->
                val last = i == points.lastIndex
                drawCircle(colors.surface, radius = (if (last) 7 else 4).dp.toPx(), center = at(p))
                drawCircle(if (last) colors.primary else colors.primary.copy(alpha = 0.55f), radius = (if (last) 5f else 2.5f).dp.toPx(), center = at(p))
            }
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

private fun plainWeight(kg: Double, unit: WeightUnit): String = when (unit) {
    WeightUnit.Kg -> OnboardingDraft.formatOneDecimal(kg) + " kg"
    WeightUnit.Lb -> OnboardingDraft.formatOneDecimal(kg * Units.LB_PER_KG) + " lb"
}

private fun ltr(text: String): String = keepLeftToRight(text)

/** "93.6 kg" (or lb). */
private fun weightText(kg: Double, unit: WeightUnit): String = ltr(plainWeight(kg, unit))

/** "−1.2 kg" / "+0.5 kg" (a real minus sign). */
private fun signed(kgChange: Double, unit: WeightUnit): String {
    val text = plainWeight(kotlin.math.abs(kgChange), unit)
    return ltr(
        when {
            kgChange < -0.05 -> "−$text"
            kgChange > 0.05 -> "+$text"
            else -> text
        },
    )
}
