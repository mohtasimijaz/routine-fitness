package io.github.mohtasimijaz.routinefitness.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import io.github.mohtasimijaz.routinefitness.ui.picture.ExercisePicture
import io.github.mohtasimijaz.routinefitness.data.library.Exercise
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutSession
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.domain.plan.DailyWalk
import io.github.mohtasimijaz.routinefitness.domain.plan.DayMeals
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanDay
import io.github.mohtasimijaz.routinefitness.ui.components.EmptyStateCard
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.RfIconButton
import io.github.mohtasimijaz.routinefitness.ui.components.RfPrimaryButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHeader
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.onboarding.fullName
import io.github.mohtasimijaz.routinefitness.ui.plan.MacroCard
import io.github.mohtasimijaz.routinefitness.ui.plan.MealRow
import io.github.mohtasimijaz.routinefitness.ui.plan.NoPlanCard
import io.github.mohtasimijaz.routinefitness.ui.plan.Pill
import io.github.mohtasimijaz.routinefitness.ui.plan.PlanLoading
import io.github.mohtasimijaz.routinefitness.ui.plan.SectionTitle
import io.github.mohtasimijaz.routinefitness.ui.plan.groupedNumber
import io.github.mohtasimijaz.routinefitness.ui.plan.labelRes
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    name: String,
    plan: FitnessPlan?,
    onOpenSettings: () -> Unit,
    onOpenWorkout: (LocalDate) -> Unit,
    onStartWorkout: (LocalDate) -> Unit,
    sessionFor: (LocalDate) -> WorkoutSession?,
    mealsFor: (PlanDay) -> DayMeals,
    isSwapped: (LocalDate, Int) -> Boolean,
    onOpenMeal: (LocalDate, Int) -> Unit,
    onOpenDiet: () -> Unit,
    onNewPlan: () -> Unit,
    hasPlan: Boolean = true,
) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val now = LocalDateTime.now()
    val today = now.toLocalDate()
    val greeting = stringResource(
        when (now.hour) {
            in 5..11 -> R.string.greeting_morning
            in 12..16 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        },
    )
    // Urdu uses the Arabic comma "،"; English a normal comma.
    val datePattern = if (locale.language == "ur") "EEEE، d MMMM" else "EEEE, d MMMM"

    TabScreenLayout {
        ScreenHeader(
            title = if (name.isBlank()) greeting else stringResource(R.string.greeting_with_name, greeting, name),
            overline = today.format(DateTimeFormatter.ofPattern(datePattern, locale)),
            action = {
                RfIconButton(
                    icon = RfIcons.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    onClick = onOpenSettings,
                )
            },
        )

        when {
            !hasPlan -> NoPlanCard(onCreatePlan = onNewPlan)
            plan == null -> PlanLoading(Modifier.height(280.dp))
            plan.isFinished(today) -> PlanComplete(onNewPlan)
            else -> {
                // Before the start day (only possible after changing answers), show day 1.
                val day = plan.day(today) ?: plan.days.first()
                val week = day.weekNumber
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(
                        text = stringResource(R.string.today_week_of, week, plan.weekCount),
                        background = colors.primarySoft,
                        content = colors.primaryInk,
                    )
                    if (plan.isRecoveryWeek(week)) {
                        Pill(
                            text = stringResource(R.string.today_recovery_week),
                            background = colors.energySoft,
                            content = colors.energyInk,
                        )
                    }
                }

                if (day.workout != null) {
                    WorkoutCard(plan, day, sessionFor(day.date), onOpenWorkout, onStartWorkout)
                } else {
                    RestDayCard(plan, day, onOpenWorkout)
                }
                WalkCard(DailyWalk.minutes(plan.profile.goal, day))

                SectionTitle(title = stringResource(R.string.today_food_title))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RfCard {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = groupedNumber(plan.targets.kcal),
                                style = EnglishTypography.headlineMedium,
                                color = colors.ink,
                            )
                            Text(
                                text = stringResource(R.string.diet_per_day),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.inkSecondary,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                    }
                    MacroCard(plan.targets.proteinG, plan.targets.carbsG, plan.targets.fatG)
                }

                SectionTitle(
                    title = stringResource(R.string.today_meals_title),
                    actionLabel = stringResource(R.string.action_full_day),
                    onAction = onOpenDiet,
                )
                RfCard {
                    mealsFor(day).items.forEachIndexed { index, portion ->
                        if (index > 0) HorizontalDivider(color = colors.line)
                        MealRow(portion, swapped = isSwapped(day.date, index), onClick = { onOpenMeal(day.date, index) })
                    }
                }
            }
        }
    }
}

/** Today's brisk walk (WHO: 150–300 minutes of moderate activity a week). */
@Composable
private fun WalkCard(minutes: Int) {
    val colors = RoutineFitnessTheme.colors
    RfCard {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.today_walk_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Pill(
                    text = stringResource(R.string.today_walk_minutes, minutes),
                    background = colors.primarySoft,
                    content = colors.primaryInk,
                )
            }
            Text(
                text = stringResource(R.string.today_walk_body),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }
    }
}

/** Green card with today's workout: start it, continue it, or see that it's done. */
@Composable
private fun WorkoutCard(
    plan: FitnessPlan,
    day: PlanDay,
    session: WorkoutSession?,
    onOpenWorkout: (LocalDate) -> Unit,
    onStartWorkout: (LocalDate) -> Unit,
) {
    val workout = day.workout ?: return
    val finishedAt = session?.finishedAtMillis
    val meta = if (session != null && finishedAt != null) {
        stringResource(R.string.workout_done_meta, ((finishedAt - session.startedAtMillis) / 60_000).toInt().coerceAtLeast(1))
    } else {
        buildList {
            add(stringResource(R.string.plan_workout_minutes, workout.estimatedMinutes))
            add(stringResource(R.string.workout_exercise_count, workout.main.size))
            if (plan.profile.place == TrainingPlace.Both) add(stringResource(workout.venue.labelRes()))
        }.joinToString(" · ")
    }
    HeroCard(
        label = stringResource(if (finishedAt != null) R.string.workout_done else R.string.today_workout_label),
        title = stringResource(workout.dayType.labelRes()),
        meta = meta,
        body = null,
        buttonText = when {
            finishedAt != null -> stringResource(R.string.action_see_workout)
            session != null -> stringResource(R.string.action_continue_workout)
            else -> stringResource(R.string.action_start_workout)
        },
        onClick = { if (finishedAt != null) onOpenWorkout(day.date) else onStartWorkout(day.date) },
        secondaryText = if (finishedAt == null) stringResource(R.string.action_see_exercises) else null,
        onSecondary = { onOpenWorkout(day.date) },
        preview = workout.main.firstOrNull()?.exercise,
    )
}

/** Rest day: what's next, and a nudge to rest well. */
@Composable
private fun RestDayCard(plan: FitnessPlan, day: PlanDay, onOpenWorkout: (LocalDate) -> Unit) {
    val locale = currentLocale()
    val next = plan.nextWorkoutAfter(day.date)
    HeroCard(
        label = stringResource(R.string.tab_today),
        title = stringResource(R.string.today_rest_title),
        meta = next?.let { nextDay ->
            nextDay.workout?.let { workout ->
                stringResource(
                    R.string.today_next_workout,
                    nextDay.date.dayOfWeek.fullName(locale),
                    stringResource(workout.dayType.labelRes()),
                )
            }
        },
        body = stringResource(R.string.today_rest_body),
        buttonText = if (next != null) stringResource(R.string.action_see_next_workout) else null,
        onClick = { next?.let { onOpenWorkout(it.date) } },
    )
}

@Composable
private fun HeroCard(
    label: String,
    title: String,
    meta: String?,
    body: String?,
    buttonText: String?,
    onClick: () -> Unit,
    secondaryText: String? = null,
    onSecondary: () -> Unit = {},
    preview: Exercise? = null,
) {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.heroBackground)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = label.uppercase(currentLocale()),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp),
                    color = colors.heroSubtle,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.heroContent,
                    modifier = Modifier.semantics { heading() },
                )
                if (meta != null) {
                    Text(text = meta, style = MaterialTheme.typography.bodySmall, color = colors.heroSubtle)
                }
            }
            // The first exercise, moving, as a taste of the workout.
            if (preview != null) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.illustrationBackground),
                ) {
                    ExercisePicture(preview, Modifier.fillMaxSize())
                }
            }
        }
        if (body != null) {
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = colors.heroContent)
        }
        if (buttonText != null) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.heroButton,
                    contentColor = colors.heroButtonContent,
                ),
            ) {
                Text(text = buttonText, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.width(10.dp))
                Icon(imageVector = RfIcons.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        if (secondaryText != null) {
            TextButton(onClick = onSecondary, modifier = Modifier.fillMaxWidth()) {
                Text(text = secondaryText, style = MaterialTheme.typography.labelLarge, color = colors.heroContent)
            }
        }
    }
}

/** After the last day of the plan. */
@Composable
private fun PlanComplete(onNewPlan: () -> Unit) {
    EmptyStateCard(
        icon = RfIcons.Check,
        title = stringResource(R.string.plan_complete_title),
        body = stringResource(R.string.plan_complete_body),
    )
    RfPrimaryButton(text = stringResource(R.string.action_new_plan), onClick = onNewPlan, trailingIcon = RfIcons.ArrowForward)
}
