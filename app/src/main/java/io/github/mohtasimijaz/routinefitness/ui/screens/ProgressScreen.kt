package io.github.mohtasimijaz.routinefitness.ui.screens

import io.github.mohtasimijaz.routinefitness.ui.theme.heroSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.log.WeightEntry
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutSession
import io.github.mohtasimijaz.routinefitness.data.log.forPlan
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.domain.plan.DayType
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.progress.finishedWorkouts
import io.github.mohtasimijaz.routinefitness.domain.progress.Progress
import io.github.mohtasimijaz.routinefitness.domain.progress.Milestones
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHeader
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.onboarding.planDate
import io.github.mohtasimijaz.routinefitness.ui.plan.NoPlanCard
import io.github.mohtasimijaz.routinefitness.ui.plan.PlanLoading
import io.github.mohtasimijaz.routinefitness.ui.plan.SectionTitle
import io.github.mohtasimijaz.routinefitness.ui.plan.groupedNumber
import io.github.mohtasimijaz.routinefitness.ui.plan.labelRes
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.LocalDate

/** Streak, totals, badges, plan completion and recent workouts, from the workouts saved on the phone. */
@Composable
fun ProgressScreen(
    plan: FitnessPlan?,
    sessions: List<WorkoutSession>,
    weights: List<WeightEntry>,
    onLogWeight: (Double) -> Unit,
    onApplyCalorieChange: (Int) -> Unit,
    profile: UserProfile,
    hasPlan: Boolean = true,
    onCreatePlan: () -> Unit = {},
) = TabScreenLayout {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    ScreenHeader(title = stringResource(R.string.progress_title))
    if (!hasPlan) {
        // The weight log belongs to the person, not the plan, so it stays visible.
        NoPlanCard(onCreatePlan)
        WeightSection(profile, weights, onLogWeight)
        return@TabScreenLayout
    }
    if (plan == null) {
        PlanLoading(Modifier.height(280.dp))
        return@TabScreenLayout
    }
    val finished = sessions.finishedWorkouts()
    // Only workouts done since this plan was made count towards its streak and progress.
    val planFinished = sessions.forPlan(profile.planCreatedAtMillis).finishedWorkouts()
    val today = LocalDate.now()
    val stats = Progress.stats(plan, finished, today, planFinished)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(stats.streak.toString(), stringResource(R.string.progress_streak), Modifier.weight(1f), highlight = true)
        StatTile(stats.workoutsDone.toString(), pluralStringResource(R.plurals.progress_workouts_done, stats.workoutsDone), Modifier.weight(1f))
        StatTile(groupedNumber(stats.minutesTrained), pluralStringResource(R.plurals.progress_minutes, stats.minutesTrained), Modifier.weight(1f))
    }
    // Before the first workout: a short nudge instead of an empty page; the badges show what's ahead.
    if (finished.isEmpty()) {
        Text(
            text = stringResource(R.string.progress_empty_body),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }

    BadgesCard(
        Milestones.overview(
            plan = plan,
            allDays = finished.map { it.date }.toSet(),
            planDays = planFinished.map { it.date }.toSet(),
            today = today,
            // The day each workout was really finished (earliest, if a day was done twice).
            finishedOn = sessions.mapNotNull { session ->
                session.finishedAtMillis?.let { LocalDate.ofEpochDay(session.epochDay) to finishedDate(it) }
            }.groupBy({ it.first }, { it.second }).mapValues { (_, dates) -> dates.min() },
        ),
    )

    RfCard {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ProgressBlock(
                title = stringResource(R.string.progress_this_week),
                detail = stringResource(R.string.progress_count_of, stats.weekWorkoutsDone, stats.weekWorkouts),
                fraction = if (stats.weekWorkouts == 0) 0f else stats.weekWorkoutsDone.toFloat() / stats.weekWorkouts,
            )
            HorizontalDivider(color = colors.line)
            ProgressBlock(
                title = stringResource(R.string.progress_plan_title),
                detail = stringResource(R.string.progress_plan_detail, stats.planWorkoutsDone, stats.planWorkouts, stats.planPercent),
                fraction = stats.planPercent / 100f,
            )
        }
    }

    WeightSection(plan.profile, weights, onLogWeight)
    CalorieCheckCard(plan, weights, onApplyCalorieChange)

    if (finished.isEmpty()) return@TabScreenLayout
    SectionTitle(title = stringResource(R.string.progress_recent))
    RfCard {
        val recent = sessions.filter { it.finishedAtMillis != null }.take(RECENT_COUNT)
        recent.forEachIndexed { index, session ->
            if (index > 0) HorizontalDivider(color = colors.line)
            val minutes = (((session.finishedAtMillis ?: 0) - session.startedAtMillis) / 60_000).toInt().coerceAtLeast(1)
            val dayType = DayType.fromKey(session.dayType)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dayType?.let { stringResource(it.labelRes()) } ?: session.dayType,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink,
                    )
                    Text(
                        text = LocalDate.ofEpochDay(session.epochDay).planDate(locale),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                }
                Text(
                    text = stringResource(R.string.amount_minutes, minutes),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primaryInk,
                )
            }
        }
    }
    Text(
        text = stringResource(R.string.progress_streak_note),
        style = MaterialTheme.typography.bodySmall,
        color = colors.inkSecondary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

private const val RECENT_COUNT = 10

private fun finishedDate(millis: Long): LocalDate =
    java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalDate()

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier, highlight: Boolean = false) {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .then(if (highlight) Modifier.heroSurface(colors) else Modifier.background(colors.surface))
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = EnglishTypography.headlineMedium,
            color = if (highlight) colors.heroContent else colors.primary,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (highlight) colors.heroSubtle else colors.inkSecondary,
        )
    }
}

@Composable
private fun ProgressBlock(title: String, detail: String, fraction: Float) {
    val colors = RoutineFitnessTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = colors.ink, modifier = Modifier.weight(1f))
            Text(text = detail, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(colors.line),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
        }
    }
}
