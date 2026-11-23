package io.github.mohtasimijaz.routinefitness.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanDay
import io.github.mohtasimijaz.routinefitness.domain.plan.WeekPhase
import io.github.mohtasimijaz.routinefitness.domain.progress.DayMark
import io.github.mohtasimijaz.routinefitness.domain.progress.DayRings
import io.github.mohtasimijaz.routinefitness.i18n.keepLeftToRight
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.plan.labelRes
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** Small flame chip in the header: planned workouts done in a row. */
@Composable
internal fun StreakChip(streak: Int) {
    val colors = RoutineFitnessTheme.colors
    val description = pluralStringResource(R.plurals.streak_cd, streak, streak)
    Row(
        modifier = Modifier
            .height(48.dp)
            .background(colors.energySoft, MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(imageVector = RfIcons.Flame, contentDescription = null, tint = colors.energyInk, modifier = Modifier.size(20.dp))
        Text(text = streak.toString(), style = EnglishTypography.titleSmall, color = colors.energyInk)
    }
}

/** Workout, walk and meals as three rings that fill up during the day. */
@Composable
internal fun DayRingsRow(rings: DayRings, walkMinutes: Int) {
    val colors = RoutineFitnessTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val workoutDone = rings.setsDone
        RingTile(
            label = stringResource(R.string.ring_workout),
            fraction = rings.workoutFraction,
            color = colors.primary,
            description = when {
                workoutDone == null -> stringResource(R.string.ring_cd_rest)
                rings.workoutFinished -> stringResource(R.string.ring_cd_workout_finished)
                else -> stringResource(R.string.ring_cd_workout, workoutDone, rings.setsTotal)
            },
            modifier = Modifier.weight(1f),
        ) {
            when {
                workoutDone == null -> RingValue(stringResource(R.string.ring_rest))
                // Finished (maybe with a skipped set): a tick, not a made-up "all sets" count.
                rings.workoutFinished -> Icon(imageVector = RfIcons.Check, contentDescription = null, tint = colors.primaryInk, modifier = Modifier.size(22.dp))
                else -> RingValue(keepLeftToRight("$workoutDone/${rings.setsTotal}"))
            }
        }
        RingTile(
            label = stringResource(R.string.ring_walk),
            fraction = rings.walkFraction,
            color = colors.walk,
            description = stringResource(if (rings.walkDone) R.string.ring_cd_walk_done else R.string.ring_cd_walk_todo),
            modifier = Modifier.weight(1f),
        ) {
            if (rings.walkDone) {
                Icon(imageVector = RfIcons.Check, contentDescription = null, tint = colors.walkInk, modifier = Modifier.size(22.dp))
            } else {
                RingValue(stringResource(R.string.today_walk_minutes, walkMinutes))
            }
        }
        RingTile(
            label = stringResource(R.string.ring_meals),
            fraction = rings.mealsFraction,
            color = colors.food,
            description = stringResource(R.string.ring_cd_meals, rings.mealsEaten, rings.mealsTotal),
            modifier = Modifier.weight(1f),
        ) {
            RingValue(keepLeftToRight("${rings.mealsEaten}/${rings.mealsTotal}"))
        }
    }
}

@Composable
private fun RingValue(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelMedium, color = RoutineFitnessTheme.colors.ink, maxLines = 1)
}

@Composable
private fun RingTile(
    label: String,
    fraction: Float,
    color: Color,
    description: String,
    modifier: Modifier = Modifier,
    center: @Composable () -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    val shown by animateFloatAsState(targetValue = fraction, animationSpec = tween(durationMillis = 600), label = "ring")
    Surface(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 6.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(color.copy(alpha = 0.18f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    if (shown > 0f) {
                        drawArc(
                            color, -90f, 360f * shown, false, Offset(inset, inset), arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                }
                center()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Shown once the workout, walk and every meal are ticked off. */
@Composable
internal fun DayCompleteCard() {
    val colors = RoutineFitnessTheme.colors
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.energySoft) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(colors.heroButton, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = RfIcons.Check, contentDescription = null, tint = colors.heroButtonContent, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = stringResource(R.string.today_day_complete_title), style = MaterialTheme.typography.titleSmall, color = colors.energyInk)
                Text(text = stringResource(R.string.today_day_complete_body), style = MaterialTheme.typography.bodySmall, color = colors.ink)
            }
        }
    }
}

/** The days of this plan week: done, missed, today, planned or rest. */
@Composable
internal fun WeekStripCard(marks: List<Pair<PlanDay, DayMark>>, done: Int, planned: Int) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    RfCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.progress_this_week),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.progress_count_of, done, planned),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
            Row {
                marks.forEach { (day, mark) ->
                    val dayName = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
                    val description = stringResource(
                        when (mark) {
                            DayMark.Done -> R.string.week_cd_done
                            DayMark.Missed -> R.string.week_cd_missed
                            DayMark.Today -> R.string.week_cd_today
                            DayMark.Upcoming -> R.string.week_cd_upcoming
                            DayMark.Rest -> R.string.week_cd_rest
                        },
                        dayName,
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clearAndSetSemantics { contentDescription = description },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            // Java has no one-letter Urdu day names (it falls back to English), so Urdu uses the short name.
                            text = day.date.dayOfWeek.getDisplayName(if (locale.language == "ur") TextStyle.SHORT else TextStyle.NARROW, locale),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mark == DayMark.Today) colors.ink else colors.inkSecondary,
                            maxLines = 1,
                        )
                        DayDot(day.date, mark)
                    }
                }
            }
        }
    }
}

@Composable
private fun DayDot(date: LocalDate, mark: DayMark) {
    val colors = RoutineFitnessTheme.colors
    val number = keepLeftToRight(date.format(DateTimeFormatter.ofPattern("d")))
    val base = Modifier.size(32.dp)
    when (mark) {
        DayMark.Done -> Box(base.background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(imageVector = RfIcons.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
        }
        DayMark.Today -> Box(base.border(2.dp, colors.primary, CircleShape), contentAlignment = Alignment.Center) {
            Text(text = number, style = EnglishTypography.labelMedium, color = colors.primaryInk)
        }
        DayMark.Upcoming -> Box(base.border(1.dp, colors.lineStrong, CircleShape), contentAlignment = Alignment.Center) {
            Text(text = number, style = EnglishTypography.labelMedium, color = colors.inkSecondary)
        }
        DayMark.Missed -> Box(base.background(colors.surfaceAlt, CircleShape), contentAlignment = Alignment.Center) {
            Text(text = number, style = EnglishTypography.labelMedium, color = colors.inkSecondary)
        }
        DayMark.Rest -> Box(base.background(colors.surfaceAlt, CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(5.dp).background(colors.inkDisabled, CircleShape))
        }
    }
}

/** The whole plan as a bar of weeks: done, this week, and what is still ahead. */
@Composable
internal fun JourneyCard(plan: FitnessPlan, week: Int, daysToGo: Int) {
    val colors = RoutineFitnessTheme.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val phase = plan.phase(week)
    RfCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.journey_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = pluralStringResource(R.plurals.journey_days_to_go, daysToGo, daysToGo),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            ) {
                val count = plan.weekCount
                val gap = (if (count > 20) 1.5f else 3f).dp.toPx()
                val segment = (size.width - gap * (count - 1)) / count
                for (index in 0 until count) {
                    val number = index + 1
                    val color = when {
                        number < week -> colors.primary
                        number == week -> colors.primary.copy(alpha = 0.55f)
                        plan.isRecoveryWeek(number) -> colors.energy.copy(alpha = 0.35f)
                        else -> colors.line
                    }
                    val position = index * (segment + gap)
                    val x = if (rtl) size.width - position - segment else position
                    drawRoundRect(color, Offset(x, 0f), Size(segment, size.height), CornerRadius(size.height / 2))
                }
            }
            Text(
                text = stringResource(R.string.journey_phase, stringResource(phase.labelRes())),
                style = MaterialTheme.typography.bodySmall,
                color = if (phase == WeekPhase.Recovery) colors.energyInk else colors.primaryInk,
            )
        }
    }
}
