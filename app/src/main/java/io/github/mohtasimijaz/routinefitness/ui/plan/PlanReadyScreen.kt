package io.github.mohtasimijaz.routinefitness.ui.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanDay
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanGenerator
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.RfPrimaryButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.onboarding.fullName
import io.github.mohtasimijaz.routinefitness.ui.onboarding.planDate
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter

/** Shown right after setup: the user's targets, week and a first look at the plan. */
@Composable
fun PlanReadyScreen(profile: UserProfile, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    BackHandler(onBack = onContinue)

    // Building a long plan takes a moment, so it runs in the background.
    val plan by produceState<FitnessPlan?>(initialValue = null, profile) {
        value = withContext(Dispatchers.Default) { PlanGenerator.generate(profile) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        AnimatedContent(
            targetState = plan,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            contentKey = { it != null },
            label = "planReady",
        ) { current ->
            if (current == null) BuildingPlan() else PlanSummary(current)
        }
        RfPrimaryButton(
            text = stringResource(R.string.action_start_plan),
            onClick = onContinue,
            enabled = plan != null,
            trailingIcon = RfIcons.ArrowForward,
            modifier = Modifier
                .padding(horizontal = ScreenHorizontalPadding)
                .padding(top = 12.dp, bottom = 16.dp),
        )
    }
}

@Composable
private fun BuildingPlan() {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = colors.primary, trackColor = colors.line)
        Text(
            text = stringResource(R.string.plan_ready_building),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Composable
private fun PlanSummary(plan: FitnessPlan) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 24.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Title
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = RfIcons.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(30.dp))
            }
            Text(
                text = stringResource(R.string.plan_ready_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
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

        TargetCard(plan)
        WeekCard(plan)
        plan.week(1).firstOrNull { it.workout != null }?.let { FirstWorkoutCard(it) }
        plan.days.firstOrNull()?.let { FirstMealsCard(it) }
        ProgressNote(plan)
    }
}

// ------------------------------------------------------------ Daily target

@Composable
private fun TargetCard(plan: FitnessPlan) {
    val colors = RoutineFitnessTheme.colors
    val targets = plan.targets
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.heroBackground)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = stringResource(R.string.plan_daily_target), style = MaterialTheme.typography.labelLarge, color = colors.heroSubtle)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = groupedNumber(targets.kcal),
                style = EnglishTypography.displaySmall.copy(fontSize = 44.sp, lineHeight = 50.sp),
                color = colors.heroContent,
            )
            Text(
                text = stringResource(R.string.unit_kcal),
                style = MaterialTheme.typography.titleSmall,
                color = colors.heroSubtle,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Text(
            text = stringResource(
                when (plan.profile.goal) {
                    Goal.LoseWeight -> R.string.plan_target_lose
                    Goal.BuildMuscle -> R.string.plan_target_build
                    Goal.StayFit -> R.string.plan_target_fit
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.heroSubtle,
        )
    }

    RfCard {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val total = (targets.proteinG * 4 + targets.carbsG * 4 + targets.fatG * 9).coerceAtLeast(1).toFloat()
            MacroStat(R.string.macro_protein, targets.proteinG, targets.proteinG * 4 / total, colors.protein, Modifier.weight(1f))
            MacroStat(R.string.macro_carbs, targets.carbsG, targets.carbsG * 4 / total, colors.carbs, Modifier.weight(1f))
            MacroStat(R.string.macro_fat, targets.fatG, targets.fatG * 9 / total, colors.fat, Modifier.weight(1f))
        }
    }
}

/** One macro: grams, name, and a small bar showing its share of the day's calories. */
@Composable
private fun MacroStat(labelRes: Int, grams: Int, share: Float, color: Color, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = stringResource(R.string.unit_grams, grams), style = EnglishTypography.titleMedium, color = colors.ink)
        Text(text = stringResource(labelRes), style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(colors.line),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(share.coerceIn(0.05f, 1f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

// ------------------------------------------------------------ Week

@Composable
private fun WeekCard(plan: FitnessPlan) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val firstWeek = plan.week(1)
    val showVenue = plan.profile.place == TrainingPlace.Both
    SectionCard(title = stringResource(R.string.plan_your_week)) {
        DayOfWeek.values().forEachIndexed { index, day ->
            if (index > 0) HorizontalDivider(color = colors.line)
            val workout = firstWeek.firstOrNull { it.date.dayOfWeek == day }?.workout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = day.fullName(locale),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (workout != null) colors.ink else colors.inkSecondary,
                    modifier = Modifier.weight(1f),
                )
                if (workout != null) {
                    if (showVenue) {
                        Text(
                            text = stringResource(workout.venue.labelRes()),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkSecondary,
                        )
                    }
                    Text(
                        text = stringResource(workout.dayType.labelRes()),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.primarySoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.plan_rest_day),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkSecondary,
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------ First workout

@Composable
private fun FirstWorkoutCard(day: PlanDay) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val workout = day.workout ?: return
    val datePattern = if (locale.language == "ur") "EEEE، d MMMM" else "EEEE, d MMM"
    SectionCard(
        title = stringResource(R.string.plan_first_workout),
        subtitle = stringResource(workout.dayType.labelRes()) + " · " +
            day.date.format(DateTimeFormatter.ofPattern(datePattern, locale)) + " · " +
            stringResource(R.string.plan_workout_minutes, workout.estimatedMinutes),
    ) {
        workout.main.forEachIndexed { index, planned ->
            if (index > 0) HorizontalDivider(color = colors.line)
            ItemRow(
                leading = (index + 1).toString(),
                title = stringResource(planned.exercise.nameRes),
                trailing = planned.amountText(),
            )
        }
        workout.finisher?.let { finisher ->
            HorizontalDivider(color = colors.line)
            ItemRow(
                leading = "+",
                title = stringResource(R.string.plan_finisher) + ": " + stringResource(finisher.exercise.nameRes),
                trailing = finisher.amountText(),
            )
        }
    }
}

// ------------------------------------------------------------ First day of meals

@Composable
private fun FirstMealsCard(day: PlanDay) {
    val colors = RoutineFitnessTheme.colors
    val meals = day.meals
    SectionCard(
        title = stringResource(R.string.plan_first_meals),
        subtitle = stringResource(R.string.plan_meals_total, groupedNumber(meals.kcal), meals.proteinG),
    ) {
        meals.items.forEachIndexed { index, portion ->
            if (index > 0) HorizontalDivider(color = colors.line)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(portion.meal.slot.labelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(portion.meal.nameRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "×" + portionText(portion.quarters),
                        style = EnglishTypography.labelLarge,
                        color = colors.primaryInk,
                    )
                    Text(
                        text = groupedNumber(portion.kcal.toInt()),
                        style = EnglishTypography.labelLarge,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(48.dp),
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------ Progress note

@Composable
private fun ProgressNote(plan: FitnessPlan) {
    val colors = RoutineFitnessTheme.colors
    val recovery = plan.recoveryWeeks
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.primarySoft)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(imageVector = RfIcons.Progress, contentDescription = null, tint = colors.primaryInk, modifier = Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.plan_tip_long_title),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primaryInk,
            )
            Text(
                text = if (recovery.isEmpty()) {
                    stringResource(R.string.plan_tip_short_body)
                } else {
                    stringResource(R.string.plan_recovery_weeks, recovery.joinToString(", "))
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink,
            )
        }
    }
}

// ------------------------------------------------------------ Shared pieces

@Composable
private fun SectionCard(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = RoutineFitnessTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
            }
        }
        RfCard(content = content)
    }
}

@Composable
private fun ItemRow(leading: String, title: String, trailing: String) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(colors.surfaceAlt, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = leading, style = EnglishTypography.labelMedium, color = colors.inkSecondary)
        }
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = colors.ink, modifier = Modifier.weight(1f))
        Text(text = trailing, style = MaterialTheme.typography.labelLarge, color = colors.primaryInk)
    }
}
