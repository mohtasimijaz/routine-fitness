package io.github.mohtasimijaz.routinefitness.ui.screens

import io.github.mohtasimijaz.routinefitness.ui.photos.RfPhoto
import io.github.mohtasimijaz.routinefitness.ui.photos.Photos
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutSession
import io.github.mohtasimijaz.routinefitness.ui.components.RfPrimaryButton
import io.github.mohtasimijaz.routinefitness.data.library.Measure
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.PlannedExercise
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.RfIconButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.onboarding.planDate
import io.github.mohtasimijaz.routinefitness.ui.picture.ExerciseThumbnail
import io.github.mohtasimijaz.routinefitness.ui.plan.Pill
import io.github.mohtasimijaz.routinefitness.ui.plan.PlanLoading
import io.github.mohtasimijaz.routinefitness.ui.plan.SectionTitle
import io.github.mohtasimijaz.routinefitness.ui.plan.amountText
import io.github.mohtasimijaz.routinefitness.ui.plan.labelRes
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.LocalDate

/** One day's workout, read-only. The guided player with timer and pictures comes in step 7. */
@Composable
fun WorkoutScreen(
    plan: FitnessPlan?,
    date: LocalDate,
    session: WorkoutSession?,
    onStart: () -> Unit,
    onOpenExercise: (String) -> Unit,
    onBack: () -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val day = plan?.day(date)
    val workout = day?.workout

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenHorizontalPadding)
                .padding(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RfIconButton(icon = RfIcons.Back, contentDescription = stringResource(R.string.cd_back), onClick = onBack)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = date.planDate(locale),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    Text(
                        text = workout?.let { stringResource(it.dayType.labelRes()) } ?: stringResource(R.string.today_rest_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.ink,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }

            when {
                plan == null -> PlanLoading(Modifier.heightIn(min = 280.dp))
                day == null || workout == null -> Text(
                    text = stringResource(R.string.today_rest_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                )
                else -> {
                    RfPhoto(
                        res = Photos.workoutDay(workout.dayType),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(22.dp)),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill(
                            text = stringResource(
                                R.string.week_phase,
                                day.weekNumber,
                                stringResource(plan.phase(day.weekNumber).labelRes()),
                            ),
                            background = colors.primarySoft,
                            content = colors.primaryInk,
                        )
                        Pill(
                            text = stringResource(R.string.plan_workout_minutes, workout.estimatedMinutes),
                            background = colors.surfaceAlt,
                            content = colors.inkSecondary,
                        )
                        Pill(
                            text = stringResource(workout.venue.labelRes()),
                            background = colors.surfaceAlt,
                            content = colors.inkSecondary,
                        )
                    }

                    ExerciseSection(stringResource(R.string.workout_warm_up), workout.warmUp, showDetails = false, onOpenExercise)
                    ExerciseSection(stringResource(R.string.workout_main), workout.main, showDetails = true, onOpenExercise)
                    workout.finisher?.let {
                        ExerciseSection(stringResource(R.string.plan_finisher), listOf(it), showDetails = false, onOpenExercise)
                    }
                    ExerciseSection(stringResource(R.string.workout_stretch), workout.stretches, showDetails = false, onOpenExercise)
                }
            }
        }
        if (workout != null) {
            val finishedAt = session?.finishedAtMillis
            if (session != null && finishedAt != null) {
                Pill(
                    text = stringResource(
                        R.string.workout_done_meta,
                        ((finishedAt - session.startedAtMillis) / 60_000).toInt().coerceAtLeast(1),
                    ),
                    background = colors.primarySoft,
                    content = colors.primaryInk,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 20.dp),
                )
            } else {
                RfPrimaryButton(
                    text = stringResource(if (session != null) R.string.action_continue_workout else R.string.action_start_workout),
                    onClick = onStart,
                    trailingIcon = RfIcons.Play,
                    modifier = Modifier
                        .padding(horizontal = ScreenHorizontalPadding)
                        .padding(top = 8.dp, bottom = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun ExerciseSection(
    title: String,
    items: List<PlannedExercise>,
    showDetails: Boolean,
    onOpenExercise: (String) -> Unit,
) {
    if (items.isEmpty()) return
    val colors = RoutineFitnessTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(title = title)
        RfCard {
            items.forEachIndexed { index, planned ->
                if (index > 0) HorizontalDivider(color = colors.line)
                ExerciseRow(planned = planned, showDetails = showDetails, onClick = { onOpenExercise(planned.exercise.id) })
            }
        }
    }
}

@Composable
private fun ExerciseRow(planned: PlannedExercise, showDetails: Boolean, onClick: () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ExerciseThumbnail(
            exercise = planned.exercise,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp)),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = stringResource(planned.exercise.nameRes), style = MaterialTheme.typography.titleSmall, color = colors.ink)
            if (showDetails && planned.exercise.measure != Measure.Minutes) {
                Text(
                    text = stringResource(R.string.workout_rest, planned.restSeconds),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
            if (showDetails && planned.tryMoreWeight) {
                Pill(
                    text = stringResource(R.string.workout_more_weight),
                    background = colors.energySoft,
                    content = colors.energyInk,
                )
            }
        }
        Text(text = planned.amountText(), style = MaterialTheme.typography.labelLarge, color = colors.primaryInk)
    }
}
