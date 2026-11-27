package io.github.mohtasimijaz.routinefitness.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import io.github.mohtasimijaz.routinefitness.ui.photos.RfPhoto
import io.github.mohtasimijaz.routinefitness.ui.photos.Photos
import io.github.mohtasimijaz.routinefitness.ui.photos.PhotoCache
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanDay
import io.github.mohtasimijaz.routinefitness.domain.plan.WeekPhase
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHeader
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.onboarding.planDate
import io.github.mohtasimijaz.routinefitness.ui.onboarding.shortName
import io.github.mohtasimijaz.routinefitness.ui.plan.DeletePlanButton
import io.github.mohtasimijaz.routinefitness.ui.plan.NoPlanCard
import io.github.mohtasimijaz.routinefitness.ui.plan.Pill
import io.github.mohtasimijaz.routinefitness.ui.plan.PlanLoading
import io.github.mohtasimijaz.routinefitness.ui.plan.labelRes
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** The whole plan, week by week. The current week starts open. */
@Composable
fun PlanScreen(
    plan: FitnessPlan?,
    isDone: (LocalDate) -> Boolean,
    onOpenWorkout: (LocalDate) -> Unit,
    hasPlan: Boolean,
    onCreatePlan: () -> Unit,
    onDeletePlan: () -> Unit,
) {
    if (plan == null || !hasPlan) {
        TabScreenLayout {
            ScreenHeader(title = stringResource(R.string.plan_title))
            if (hasPlan) PlanLoading(Modifier.height(280.dp)) else NoPlanCard(onCreatePlan)
        }
        return
    }
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val today = LocalDate.now()
    val current = plan.currentWeek(today)
    var openWeeks by rememberSaveable { mutableStateOf(listOf(current)) }
    // List items: 0 = title, 1 = numbers, then one per week. Start near the current week.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = if (current > 2) current else 0)

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ScreenHeader(title = stringResource(R.string.plan_title))
                Text(
                    text = stringResource(
                        R.string.plan_ready_dates,
                        pluralStringResource(R.plurals.weeks_count, plan.weekCount, plan.weekCount),
                        plan.startDate.planDate(locale),
                        plan.endDate.planDate(locale),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                )
            }
        }
        item {
            Row(
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Stat(plan.profile.trainingDays.size.toString(), stringResource(R.string.plan_stat_days), Modifier.weight(1f))
                Stat("$current/${plan.weekCount}", stringResource(R.string.plan_stat_week), Modifier.weight(1f))
                Stat(plan.daysToGo(today).toString(), pluralStringResource(R.plurals.plan_stat_left, plan.daysToGo(today)), Modifier.weight(1f))
            }
        }
        items(items = (1..plan.weekCount).toList(), key = { it }) { week ->
            val open = week in openWeeks
            WeekCard(
                plan = plan,
                week = week,
                isCurrent = week == current,
                open = open,
                today = today,
                isDone = isDone,
                onToggle = { openWeeks = if (open) openWeeks - week else openWeeks + week },
                onOpenWorkout = onOpenWorkout,
            )
        }
        item(key = "delete") {
            // Kept at the very end, away from everyday taps; it always asks first.
            DeletePlanButton(onDeletePlan = onDeletePlan, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    RfCard(modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = value, style = EnglishTypography.headlineSmall, color = colors.primaryInk, maxLines = 1)
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        }
    }
}

@Composable
private fun WeekCard(
    plan: FitnessPlan,
    week: Int,
    isCurrent: Boolean,
    open: Boolean,
    today: LocalDate,
    isDone: (LocalDate) -> Boolean,
    onToggle: () -> Unit,
    onOpenWorkout: (LocalDate) -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val days = plan.week(week)
    val phase = plan.phase(week)
    val rangePattern = if (locale.language == "ur") "d MMMM" else "d MMM"
    val formatter = DateTimeFormatter.ofPattern(rangePattern, locale)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val stateText = stringResource(if (open) R.string.state_expanded else R.string.state_collapsed)

    RfCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = stateText }
                .heightIn(min = 64.dp)
                .padding(start = 18.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.week_phase, week, stringResource(phase.labelRes())),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (phase == WeekPhase.Recovery) colors.energyInk else colors.ink,
                )
                Text(
                    text = stringResource(
                        R.string.date_range,
                        days.first().date.format(formatter),
                        days.last().date.format(formatter),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
            val trainingDays = days.filter { it.workout != null }
            val doneCount = trainingDays.count { isDone(it.date) }
            if (doneCount > 0) {
                Pill(
                    text = stringResource(R.string.plan_week_done, doneCount, trainingDays.size),
                    background = colors.surfaceAlt,
                    content = colors.inkSecondary,
                )
            }
            if (isCurrent) {
                Pill(text = stringResource(R.string.plan_this_week), background = colors.primarySoft, content = colors.primaryInk)
            }
            Icon(
                imageVector = RfIcons.ChevronForward,
                contentDescription = null,
                tint = colors.inkSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (!open) 0f else if (isRtl) -90f else 90f),
            )
        }
        if (open) {
            days.forEach { day ->
                HorizontalDivider(color = colors.line)
                DayRow(plan, day, isToday = day.date == today, done = isDone(day.date), onOpenWorkout = onOpenWorkout)
            }
        }
    }
}

@Composable
private fun DayRow(plan: FitnessPlan, day: PlanDay, isToday: Boolean, done: Boolean, onOpenWorkout: (LocalDate) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val workout = day.workout
    val rowModifier = if (workout != null) {
        Modifier.clickable(role = Role.Button) { onOpenWorkout(day.date) }
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(rowModifier)
            .heightIn(min = 60.dp)
            .padding(start = 18.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = day.date.dayOfWeek.shortName(locale), style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary, maxLines = 1)
            Text(text = day.date.dayOfMonth.toString(), style = EnglishTypography.titleSmall, color = colors.ink)
        }
        // Small photo of the workout type; rest days keep the space so the names line up.
        if (workout != null) {
            RfPhoto(
                res = Photos.workoutDay(workout.dayType),
                contentDescription = null,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
                widthPx = PhotoCache.THUMB_WIDTH,
            )
        } else {
            Spacer(Modifier.width(40.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = workout?.let { stringResource(it.dayType.labelRes()) } ?: stringResource(R.string.plan_rest_day),
                style = MaterialTheme.typography.titleSmall,
                color = if (workout != null) colors.ink else colors.inkSecondary,
            )
            if (workout != null) {
                val meta = buildList {
                    add(stringResource(R.string.plan_workout_minutes, workout.estimatedMinutes))
                    if (plan.profile.place == TrainingPlace.Both) add(stringResource(workout.venue.labelRes()))
                }.joinToString(" · ")
                Text(text = meta, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
            }
        }
        // Stacked, so the name and time keep their width when a day is both done and today.
        if ((done && workout != null) || isToday) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (done && workout != null) {
                    Pill(text = stringResource(R.string.workout_done), background = colors.primarySoft, content = colors.primaryInk)
                }
                if (isToday) {
                    Pill(text = stringResource(R.string.tab_today), background = colors.primary, content = colors.onPrimary)
                }
            }
        }
        if (workout != null) {
            Icon(imageVector = RfIcons.ChevronForward, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
        }
    }
}
