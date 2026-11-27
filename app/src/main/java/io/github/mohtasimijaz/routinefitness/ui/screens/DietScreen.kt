package io.github.mohtasimijaz.routinefitness.ui.screens

import io.github.mohtasimijaz.routinefitness.i18n.keepLeftToRight
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.components.AreaCard
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import io.github.mohtasimijaz.routinefitness.data.profile.Units
import io.github.mohtasimijaz.routinefitness.domain.plan.DayMeals
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanDay
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHeader
import io.github.mohtasimijaz.routinefitness.ui.onboarding.OnboardingDraft
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.onboarding.labelRes
import io.github.mohtasimijaz.routinefitness.ui.onboarding.planDate
import io.github.mohtasimijaz.routinefitness.ui.onboarding.shortName
import io.github.mohtasimijaz.routinefitness.ui.plan.MacroCard
import io.github.mohtasimijaz.routinefitness.ui.plan.MealRow
import io.github.mohtasimijaz.routinefitness.ui.plan.NoPlanCard
import io.github.mohtasimijaz.routinefitness.ui.plan.Pill
import io.github.mohtasimijaz.routinefitness.ui.plan.PlanLoading
import io.github.mohtasimijaz.routinefitness.ui.plan.SectionTitle
import io.github.mohtasimijaz.routinefitness.ui.plan.groupedNumber
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.LocalDate

/** Meals for any day of the plan, with the daily target. Opens on today. */
@Composable
fun DietScreen(
    plan: FitnessPlan?,
    mealsFor: (PlanDay) -> DayMeals,
    isSwapped: (LocalDate, Int) -> Boolean,
    onOpenMeal: (LocalDate, Int) -> Unit,
    hasPlan: Boolean = true,
    onCreatePlan: () -> Unit = {},
) {
    val colors = RoutineFitnessTheme.colors
    TabScreenLayout {
        ScreenHeader(title = stringResource(R.string.diet_title))
        if (!hasPlan) {
            NoPlanCard(onCreatePlan)
            return@TabScreenLayout
        }
        if (plan == null) {
            PlanLoading(Modifier.height(280.dp))
            return@TabScreenLayout
        }
        val locale = currentLocale()
        val profile = plan.profile
        val todayIndex = plan.dayIndex(LocalDate.now()).coerceIn(0, plan.days.lastIndex)
        var selected by rememberSaveable(plan.startDate, plan.days.size) { mutableIntStateOf(todayIndex) }
        val day = plan.days[selected.coerceIn(0, plan.days.lastIndex)]
        val meals = mealsFor(day)

        Pill(
            text = stringResource(
                R.string.diet_chip,
                stringResource(profile.dietType.labelRes()),
                stringResource(profile.foodStyle.labelRes()),
            ),
            background = colors.surfaceAlt,
            content = colors.inkSecondary,
        )

        DayStrip(plan.days, selected, todayIndex, onSelect = { selected = it })

        // Daily target
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AreaCard(icon = RfIcons.Diet, tile = colors.food, tint = colors.foodSoft) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = groupedNumber(plan.targets.kcal), style = EnglishTypography.headlineMedium, color = colors.ink)
                        Text(
                            text = stringResource(R.string.diet_per_day),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    val weight = keepLeftToRight(when (profile.weightUnit) {
                        WeightUnit.Kg -> OnboardingDraft.formatOneDecimal(profile.weightKg) + " kg"
                        WeightUnit.Lb -> OnboardingDraft.formatOneDecimal(profile.weightKg * Units.LB_PER_KG) + " lb"
                    })
                    Text(
                        text = stringResource(profile.goal.labelRes()) + " · " + weight,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                }
            }
            MacroCard(plan.targets.proteinG, plan.targets.carbsG, plan.targets.fatG)
        }

        // The chosen day's meals
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(title = day.date.planDate(locale))
            RfCard {
                meals.items.forEachIndexed { index, portion ->
                    if (index > 0) HorizontalDivider(color = colors.line)
                    MealRow(
                        portion,
                        showMacros = true,
                        swapped = isSwapped(day.date, index),
                        onClick = { onOpenMeal(day.date, index) },
                        showPhoto = true,
                    )
                }
            }
            Text(
                text = stringResource(
                    R.string.diet_day_total,
                    groupedNumber(meals.kcal),
                    groupedNumber(plan.targets.kcal),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

/** Swipeable row of every day in the plan; today has a small dot. */
@Composable
private fun DayStrip(days: List<PlanDay>, selected: Int, todayIndex: Int, onSelect: (Int) -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selected - 2).coerceAtLeast(0))
    LazyRow(
        state = listState,
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(days, key = { _, day -> day.date.toEpochDay() }) { index, day ->
            val isSelected = index == selected
            val shape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .width(56.dp)
                    .clip(shape)
                    .background(if (isSelected) colors.primary else colors.surface)
                    .border(BorderStroke(1.dp, if (isSelected) colors.primary else colors.line), shape)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = day.date.dayOfWeek.shortName(locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) colors.onPrimary else colors.inkSecondary,
                    maxLines = 1,
                )
                Text(
                    text = day.date.dayOfMonth.toString(),
                    style = EnglishTypography.titleMedium,
                    color = if (isSelected) colors.onPrimary else colors.ink,
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(
                            color = when {
                                index != todayIndex -> Color.Transparent
                                isSelected -> colors.onPrimary
                                else -> colors.primary
                            },
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
}
