package io.github.mohtasimijaz.routinefitness.ui.screens

import io.github.mohtasimijaz.routinefitness.ui.theme.heroSurface
import io.github.mohtasimijaz.routinefitness.ui.photos.RfPhoto
import io.github.mohtasimijaz.routinefitness.ui.photos.Photos
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.library.Cuisine
import io.github.mohtasimijaz.routinefitness.data.library.MealKind
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.MealPortion
import io.github.mohtasimijaz.routinefitness.domain.plan.MealSwapper
import io.github.mohtasimijaz.routinefitness.ui.components.RfIconButton
import io.github.mohtasimijaz.routinefitness.ui.components.RfPrimaryButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.onboarding.planDate
import io.github.mohtasimijaz.routinefitness.ui.plan.IngredientsCard
import io.github.mohtasimijaz.routinefitness.ui.plan.MacroCard
import io.github.mohtasimijaz.routinefitness.ui.plan.Pill
import io.github.mohtasimijaz.routinefitness.ui.plan.PlanLoading
import io.github.mohtasimijaz.routinefitness.ui.plan.groupedNumber
import io.github.mohtasimijaz.routinefitness.ui.plan.labelRes
import io.github.mohtasimijaz.routinefitness.ui.plan.portionText
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.LocalDate

/**
 * One meal of one day: what it is, the portion, calories and macros,
 * and a Swap button for a similar meal that fits the same diet.
 */
@Composable
fun MealScreen(
    plan: FitnessPlan?,
    date: LocalDate,
    position: Int,
    /** That day's swaps, by position. */
    swaps: Map<Int, MealPortion>,
    onSwap: (MealPortion?) -> Unit,
    onBack: () -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    val locale = currentLocale()
    val day = plan?.day(date)
    val original = day?.meals?.items?.getOrNull(position)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        RfIconButton(icon = RfIcons.Back, contentDescription = stringResource(R.string.cd_back), onClick = onBack)
        if (plan == null || original == null) {
            PlanLoading(Modifier.height(280.dp))
            return@Column
        }
        val current = swaps[position] ?: original
        val dayItems = checkNotNull(day).meals.items.mapIndexed { i, p -> swaps[i] ?: p }
        val next = MealSwapper.next(plan.profile, original, current, dayItems, position)
        val meal = current.meal

        // A photo of the dish when there is a true match; it cross-fades when the meal is swapped.
        Photos.meal(meal.id)?.let { firstPhoto ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Crossfade(targetState = Photos.meal(meal.id) ?: firstPhoto, animationSpec = tween(350), label = "mealPhoto") { photo ->
                    RfPhoto(
                        res = photo,
                        contentDescription = stringResource(meal.nameRes),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(24.dp)),
                        alignment = Alignment.Center,
                    )
                }
                Text(
                    text = stringResource(R.string.meal_photo_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(meal.slot.labelRes()) + " · " + date.planDate(locale),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
            Text(
                text = stringResource(meal.nameRes),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(
                text = stringResource(if (meal.cuisine == Cuisine.Pakistani) R.string.food_pakistani else R.string.food_international),
                background = colors.surfaceAlt,
                content = colors.inkSecondary,
            )
            Pill(
                text = stringResource(
                    when (meal.kind) {
                        MealKind.Veg -> R.string.meal_kind_veg
                        MealKind.Egg -> R.string.meal_kind_egg
                        MealKind.Meat -> R.string.meal_kind_meat
                    },
                ),
                background = when (meal.kind) {
                    MealKind.Veg -> colors.primarySoft
                    MealKind.Egg -> colors.energySoft
                    MealKind.Meat -> colors.surfaceAlt
                },
                content = when (meal.kind) {
                    MealKind.Veg -> colors.veg
                    MealKind.Egg -> colors.energyInk
                    MealKind.Meat -> colors.nonVeg
                },
            )
        }

        // Portion and calories
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .heroSurface(colors)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = stringResource(R.string.meal_portion), style = MaterialTheme.typography.labelLarge, color = colors.heroSubtle)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "×" + portionText(current.quarters), style = EnglishTypography.displaySmall, color = colors.heroContent)
                Text(
                    text = stringResource(R.string.meal_kcal, groupedNumber(current.kcal.toInt())),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.heroSubtle,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            Text(text = stringResource(R.string.meal_portion_note), style = MaterialTheme.typography.bodySmall, color = colors.heroSubtle)
        }
        MacroCard(current.proteinG.toInt(), current.carbsG.toInt(), current.fatG.toInt())
        IngredientsCard(mealId = meal.id, quarters = current.quarters)

        if (current != original) {
            Text(
                text = stringResource(R.string.meal_swapped_from, stringResource(original.meal.nameRes)),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }
        if (next != null) {
            RfPrimaryButton(
                text = stringResource(R.string.meal_swap),
                onClick = { onSwap(if (next == original) null else next) },
                trailingIcon = RfIcons.Switch,
            )
        } else {
            Text(text = stringResource(R.string.meal_swap_none), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        }
        if (current != original) {
            TextButton(onClick = { onSwap(null) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.meal_undo_swap), style = MaterialTheme.typography.labelLarge, color = colors.primaryInk)
            }
        }
    }
}
