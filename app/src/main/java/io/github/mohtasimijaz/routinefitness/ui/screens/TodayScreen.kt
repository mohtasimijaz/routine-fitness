package io.github.mohtasimijaz.routinefitness.ui.screens

import io.github.mohtasimijaz.routinefitness.ui.theme.heroGlow
import androidx.compose.foundation.BorderStroke
import io.github.mohtasimijaz.routinefitness.ui.photos.RfPhoto
import io.github.mohtasimijaz.routinefitness.ui.photos.Photos
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.log.DayChecks
import io.github.mohtasimijaz.routinefitness.data.log.SetLog
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutSession
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.domain.plan.DailyWalk
import io.github.mohtasimijaz.routinefitness.domain.plan.DayMeals
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanDay
import io.github.mohtasimijaz.routinefitness.domain.progress.CoachLine
import io.github.mohtasimijaz.routinefitness.domain.progress.DayRings
import io.github.mohtasimijaz.routinefitness.domain.progress.FinishedWorkout
import io.github.mohtasimijaz.routinefitness.domain.progress.Progress
import io.github.mohtasimijaz.routinefitness.domain.progress.TodayCoach
import io.github.mohtasimijaz.routinefitness.domain.progress.WeekStrip
import io.github.mohtasimijaz.routinefitness.ui.components.AreaCard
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

/** What the user has done today, for the rings, the streak and the coach line. */
data class TodayActivity(
    /** Finished workouts that belong to this plan. */
    val planFinished: List<FinishedWorkout> = emptyList(),
    /** Sets saved so far for today's workout. */
    val todaySets: List<SetLog> = emptyList(),
    /** Walk and meals ticked off today. */
    val checks: DayChecks = DayChecks.None,
)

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
    activity: TodayActivity = TodayActivity(),
    onWalkDone: (LocalDate, Boolean) -> Unit = { _, _ -> },
    onMealEaten: (LocalDate, Int, Boolean) -> Unit = { _, _, _ -> },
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
    val activePlan = plan?.takeIf { hasPlan && !it.isFinished(today) }
    val stats = activePlan?.let { Progress.stats(it, activity.planFinished, today) }

    TabScreenLayout {
        ScreenHeader(
            title = if (name.isBlank()) greeting else stringResource(R.string.greeting_with_name, greeting, name),
            overline = today.format(DateTimeFormatter.ofPattern(datePattern, locale)),
            action = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (stats != null && stats.streak > 0) StreakChip(stats.streak)
                    RfIconButton(
                        icon = RfIcons.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        onClick = onOpenSettings,
                    )
                }
            },
        )

        when {
            !hasPlan -> NoPlanCard(onCreatePlan = onNewPlan)
            plan == null -> PlanLoading(Modifier.height(280.dp))
            plan.isFinished(today) -> PlanComplete(onNewPlan)
            else -> {
                // Before the start day (only possible after changing answers), show day 1.
                val day = plan.day(today) ?: plan.days.first()
                // Ticks are only for today itself, never for a day that hasn't come yet.
                val canTick = day.date == today
                val session = sessionFor(day.date)
                val meals = mealsFor(day)
                val checks = if (canTick) activity.checks else DayChecks.None
                val walkMinutes = DailyWalk.minutes(plan.profile.goal, day)
                val rings = DayRings.of(day, session, activity.todaySets, checks, meals.items.size)
                val line = TodayCoach.line(plan, day, session, stats?.streak ?: 0, activity.planFinished.size)

                TodayHero(plan, day, session, line, stats?.streak ?: 0, name, onOpenWorkout, onStartWorkout)
                DayRingsRow(rings, walkMinutes)
                if (rings.isComplete) DayCompleteCard()
                WeekStripCard(
                    marks = WeekStrip.marks(plan, today, activity.planFinished.map { it.date }.toSet()),
                    done = stats?.weekWorkoutsDone ?: 0,
                    planned = stats?.weekWorkouts ?: 0,
                )
                JourneyCard(plan, day.weekNumber, plan.daysToGo(today))
                WalkCard(walkMinutes, done = checks.walkDone, canTick = canTick, onDone = { onWalkDone(day.date, it) })

                SectionTitle(title = stringResource(R.string.today_food_title))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AreaCard(icon = RfIcons.Diet, tile = colors.food, tint = colors.foodSoft) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    meals.items.forEachIndexed { index, portion ->
                        if (index > 0) HorizontalDivider(color = colors.line)
                        MealRow(
                            portion,
                            swapped = isSwapped(day.date, index),
                            onClick = { onOpenMeal(day.date, index) },
                            eaten = if (canTick) index in checks.mealsEaten else null,
                            onEatenChange = { onMealEaten(day.date, index, it) },
                            showPhoto = true,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The big card at the top: where the user is in the plan, today's workout (or rest),
 * an encouraging line based on what they have done, and one clear button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayHero(
    plan: FitnessPlan,
    day: PlanDay,
    session: WorkoutSession?,
    line: CoachLine,
    streak: Int,
    name: String,
    onOpenWorkout: (LocalDate) -> Unit,
    onStartWorkout: (LocalDate) -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val workout = day.workout
    val finishedAt = session?.finishedAtMillis
    val dayNumber = plan.dayIndex(day.date) + 1
    val title = if (workout != null) stringResource(workout.dayType.labelRes()) else stringResource(R.string.today_rest_title)
    val next = if (workout == null) plan.nextWorkoutAfter(day.date) else null

    // A real photo of today's training behind a soft tint of the card colours: the text side stays
    // solid for easy reading, the photo shows through on the other side, then the card's glow on top.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tint = listOf(colors.heroBackground.copy(alpha = 0.95f), colors.heroMid.copy(alpha = 0.86f), colors.heroBackgroundEnd.copy(alpha = 0.3f))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.heroBrush),
    ) {
        RfPhoto(
            res = if (workout != null) Photos.workoutDay(workout.dayType) else Photos.restDay,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            alignment = Alignment.CenterEnd,
        )
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(if (rtl) tint.reversed() else tint)))
        Box(Modifier.matchParentSize().heroGlow(colors))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.today_day_of, dayNumber, plan.days.size) + " · " +
                    stringResource(R.string.today_week_of, day.weekNumber, plan.weekCount),
                style = MaterialTheme.typography.labelMedium,
                color = colors.heroSubtle,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (name.isBlank()) title else stringResource(R.string.today_hero_title_named, title, name),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.heroContent,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            Text(text = coachText(line, streak), style = MaterialTheme.typography.bodyMedium, color = colors.heroSubtle)

            // Details as small chips on their own line, well apart from the button.
            val chips = buildList {
                if (workout != null) {
                    if (session != null && finishedAt != null) {
                        val minutes = ((finishedAt - session.startedAtMillis) / 60_000).toInt().coerceAtLeast(1)
                        add(RfIcons.Check to stringResource(R.string.workout_done_meta, minutes))
                    } else {
                        add(RfIcons.Workout to stringResource(R.string.workout_exercise_count, workout.main.size))
                        add(RfIcons.Clock to stringResource(R.string.plan_workout_minutes, workout.estimatedMinutes))
                        if (plan.profile.place == TrainingPlace.Both) add(null to stringResource(workout.venue.labelRes()))
                    }
                } else {
                    next?.workout?.let {
                        add(RfIcons.Plan to stringResource(R.string.today_next_workout, next.date.dayOfWeek.fullName(locale), stringResource(it.dayType.labelRes())))
                    }
                }
                if (plan.isRecoveryWeek(day.weekNumber)) add(null to stringResource(R.string.today_recovery_week))
            }
            if (chips.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chips.forEach { (icon, text) -> HeroChip(icon, text) }
                }
            }

            val buttonText = when {
                workout == null -> if (next != null) stringResource(R.string.action_see_next_workout) else null
                finishedAt != null -> stringResource(R.string.action_see_workout)
                session != null -> stringResource(R.string.action_continue_workout)
                else -> stringResource(R.string.action_start_workout)
            }
            if (buttonText != null) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button(
                        onClick = {
                            when {
                                workout == null -> next?.let { onOpenWorkout(it.date) }
                                finishedAt != null -> onOpenWorkout(day.date)
                                else -> onStartWorkout(day.date)
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.heroButton,
                            contentColor = colors.heroButtonContent,
                        ),
                    ) {
                        val playing = workout != null && finishedAt == null
                        Icon(
                            imageVector = if (playing) RfIcons.Play else RfIcons.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = buttonText, style = MaterialTheme.typography.labelLarge)
                    }
                    if (workout != null && finishedAt == null) {
                        TextButton(onClick = { onOpenWorkout(day.date) }) {
                            Text(
                                text = stringResource(R.string.action_exercises),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.heroContent,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = RfIcons.ChevronForward,
                                contentDescription = null,
                                tint = colors.heroContent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroChip(icon: ImageVector?, text: String) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = Modifier
            .border(BorderStroke(1.dp, colors.heroSubtle.copy(alpha = 0.6f)), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(imageVector = icon, contentDescription = null, tint = colors.heroSubtle, modifier = Modifier.size(14.dp))
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = colors.heroSubtle, maxLines = 1)
    }
}

@Composable
private fun coachText(line: CoachLine, streak: Int): String = when (line) {
    CoachLine.DoneToday -> stringResource(R.string.coach_done_today)
    CoachLine.InProgress -> stringResource(R.string.coach_in_progress)
    CoachLine.RestDay -> stringResource(R.string.today_rest_body)
    CoachLine.FirstWorkout -> stringResource(R.string.coach_first_workout)
    CoachLine.FinalWeek -> stringResource(R.string.coach_final_week)
    CoachLine.Streak -> pluralStringResource(R.plurals.coach_streak, streak, streak)
    CoachLine.KeepGoing -> stringResource(R.string.coach_keep_going)
    CoachLine.FreshStart -> stringResource(R.string.coach_fresh_start)
}

/** Today's brisk walk (WHO: 150–300 minutes of moderate activity a week), with a tick when done. */
@Composable
private fun WalkCard(minutes: Int, done: Boolean, canTick: Boolean, onDone: (Boolean) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    AreaCard(icon = RfIcons.Walk, tile = colors.walk, tint = colors.walkSoft) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.today_walk_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Pill(
                    text = stringResource(R.string.today_walk_minutes, minutes),
                    background = colors.surface.copy(alpha = if (colors.isDark) 0.12f else 0.75f),
                    content = colors.walkInk,
                )
            }
            Text(
                text = stringResource(R.string.today_walk_body),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
            if (canTick) {
                Spacer(Modifier.height(4.dp))
                val shape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(shape)
                        .then(
                            if (done) Modifier.background(colors.walk) else Modifier.border(1.dp, colors.walk, shape),
                        )
                        .toggleable(value = done, role = Role.Checkbox, onValueChange = onDone)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val content = if (done) (if (colors.isDark) colors.background else colors.surface) else colors.walkInk
                    Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                        if (done) Icon(imageVector = RfIcons.Check, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
                        else Box(Modifier.size(14.dp).border(1.5.dp, content, RoundedCornerShape(50)))
                    }
                    Text(
                        text = stringResource(if (done) R.string.walk_done else R.string.walk_mark_done),
                        style = MaterialTheme.typography.labelLarge,
                        color = content,
                    )
                }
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
