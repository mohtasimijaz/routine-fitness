package io.github.mohtasimijaz.routinefitness.ui.plan

import kotlin.math.roundToInt
import io.github.mohtasimijaz.routinefitness.data.library.MealSlot
import io.github.mohtasimijaz.routinefitness.data.library.Meal
import io.github.mohtasimijaz.routinefitness.ui.photos.PhotoCache
import io.github.mohtasimijaz.routinefitness.ui.photos.Photos
import io.github.mohtasimijaz.routinefitness.ui.photos.RfPhoto
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.TextButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.mohtasimijaz.routinefitness.ui.components.RfPrimaryButton
import io.github.mohtasimijaz.routinefitness.ui.components.EmptyStateCard
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.domain.plan.MealPortion
import io.github.mohtasimijaz.routinefitness.domain.plan.WeekPhase
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.theme.EnglishTypography
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import io.github.mohtasimijaz.routinefitness.ui.components.RfAlertDialog

fun WeekPhase.labelRes(): Int = when (this) {
    WeekPhase.Foundation -> R.string.phase_foundation
    WeekPhase.Build -> R.string.phase_build
    WeekPhase.Peak -> R.string.phase_peak
    WeekPhase.Recovery -> R.string.phase_recovery
}

/** Shown on Today, Plan, Diet and Progress after "Delete plan". */
@Composable
fun NoPlanCard(onCreatePlan: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EmptyStateCard(
            icon = RfIcons.Plan,
            title = stringResource(R.string.no_plan_title),
            body = stringResource(R.string.no_plan_body),
        )
        RfPrimaryButton(
            text = stringResource(R.string.action_create_new_plan),
            onClick = onCreatePlan,
            trailingIcon = RfIcons.ArrowForward,
        )
    }
}

/** Red "Delete plan" button that asks before deleting. */
@Composable
fun DeletePlanButton(onDeletePlan: () -> Unit, modifier: Modifier = Modifier) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { confirm = true },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
    ) {
        Text(stringResource(R.string.settings_delete_plan), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
    }
    if (confirm) {
        DeletePlanDialog(
            onConfirm = {
                confirm = false
                onDeletePlan()
            },
            onDismiss = { confirm = false },
        )
    }
}

/** "Delete your plan?" with what goes and what stays. */
@Composable
fun DeletePlanDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    RfAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_plan_title)) },
        text = { Text(stringResource(R.string.delete_plan_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.delete_plan_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.weight_cancel), color = colors.inkSecondary)
            }
        },
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.inkSecondary,
    )
}

/** Spinner shown for the second or two while the plan is being built. */
@Composable
fun PlanLoading(modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    Column(
        modifier = modifier.fillMaxSize(),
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

/** Section title with an optional small link on the other side (e.g. "Full day"). */
@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: () -> Unit = {}) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (actionLabel != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge, color = colors.primaryInk)
                Icon(imageVector = RfIcons.ChevronForward, contentDescription = null, tint = colors.primaryInk, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Small rounded label, e.g. "Week 3 of 12" or "Today". */
@Composable
fun Pill(
    text: String,
    background: Color,
    content: Color,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium,
) {
    Text(
        text = text,
        style = style,
        color = content,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

/** Protein, carbs and fat in grams, each with a ring showing its share of the calories. */
@Composable
fun MacroCard(proteinG: Int, carbsG: Int, fatG: Int, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    RfCard(modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val total = (proteinG * 4 + carbsG * 4 + fatG * 9).coerceAtLeast(1).toFloat()
            MacroStat(R.string.macro_protein, proteinG, proteinG * 4 / total, colors.protein, Modifier.weight(1f))
            MacroStat(R.string.macro_carbs, carbsG, carbsG * 4 / total, colors.carbs, Modifier.weight(1f))
            MacroStat(R.string.macro_fat, fatG, fatG * 9 / total, colors.fat, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MacroStat(labelRes: Int, grams: Int, share: Float, color: Color, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    val label = stringResource(labelRes)
    val percent = (share * 100).roundToInt()
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Ring: this nutrient's share of the day's calories.
        Canvas(
            modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = "$label $percent%" },
        ) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(colors.line, 0f, 360f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke))
            drawArc(
                color, -90f, 360f * share.coerceIn(0.03f, 1f), useCenter = false, topLeft = Offset(inset, inset), size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Text(text = stringResource(R.string.unit_grams, grams), style = EnglishTypography.titleMedium, color = colors.ink)
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
    }
}

/**
 * One meal: time of day, name, portion and calories.
 * With [showMacros], a second line shows protein, carbs and fat.
 * With [eaten] (Today only), a tick circle at the start marks the meal as eaten.
 */
@Composable
fun MealRow(
    portion: MealPortion,
    modifier: Modifier = Modifier,
    showMacros: Boolean = false,
    swapped: Boolean = false,
    onClick: (() -> Unit)? = null,
    eaten: Boolean? = null,
    onEatenChange: (Boolean) -> Unit = {},
    showPhoto: Boolean = false,
) {
    val colors = RoutineFitnessTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = if (eaten != null) 6.dp else 18.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (eaten != null) {
            val label = stringResource(R.string.meal_tick_label, stringResource(portion.meal.nameRes))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    // TalkBack reads the label with the tick: "Eaten: <meal>, checked".
                    .semantics { contentDescription = label }
                    .toggleable(value = eaten, role = Role.Checkbox, onValueChange = onEatenChange),
                contentAlignment = Alignment.Center,
            ) {
                if (eaten) {
                    Box(Modifier.size(26.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(imageVector = RfIcons.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Box(Modifier.size(26.dp).border(2.dp, colors.lineStrong, CircleShape))
                }
            }
        }
        if (showPhoto) {
            MealThumbnail(portion.meal, Modifier.padding(end = 12.dp))
        }
        MealRowText(portion, showMacros, swapped, Modifier.weight(1f).padding(vertical = 12.dp))
    }
}

/**
 * 56 dp rounded photo of the meal. Meals without a matching photo show a tile in their meal-time
 * colour instead, so every row lines up and no wrong dish is shown.
 */
@Composable
fun MealThumbnail(meal: Meal, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val photo = Photos.meal(meal.id)
    if (photo != null) {
        // A faint outline keeps the rounded shape visible when a photo has a white background.
        RfPhoto(
            photo,
            contentDescription = null,
            modifier = modifier.size(56.dp).clip(shape).border(1.dp, colors.line, shape),
            widthPx = PhotoCache.THUMB_WIDTH,
            alignment = Alignment.Center,
        )
    } else {
        val (tile, ink) = when (meal.slot) {
            MealSlot.Breakfast -> colors.breakfastSoft to colors.breakfastInk
            MealSlot.Lunch -> colors.lunchSoft to colors.lunchInk
            MealSlot.Dinner -> colors.dinnerSoft to colors.dinnerInk
            MealSlot.Snack -> colors.snackSoft to colors.snackInk
        }
        Box(modifier.size(56.dp).clip(shape).background(tile), contentAlignment = Alignment.Center) {
            Icon(imageVector = RfIcons.Diet, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun MealRowText(portion: MealPortion, showMacros: Boolean, swapped: Boolean, modifier: Modifier) {
    val colors = RoutineFitnessTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Meal time as a coloured tag (each time of day has its own colour).
            val (tagBackground, tagText) = when (portion.meal.slot) {
                MealSlot.Breakfast -> colors.breakfastSoft to colors.breakfastInk
                MealSlot.Lunch -> colors.lunchSoft to colors.lunchInk
                MealSlot.Dinner -> colors.dinnerSoft to colors.dinnerInk
                MealSlot.Snack -> colors.snackSoft to colors.snackInk
            }
            Pill(text = stringResource(portion.meal.slot.labelRes()), background = tagBackground, content = tagText)
            Text(
                text = if (swapped) stringResource(R.string.meal_swapped) else "",
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.meal_kcal, groupedNumber(portion.kcal.toInt())),
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(portion.meal.nameRes),
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            Pill(
                text = "×" + portionText(portion.quarters),
                background = colors.primarySoft,
                content = colors.primaryInk,
                style = EnglishTypography.labelMedium,
            )
        }
        if (showMacros) {
            Text(
                text = stringResource(
                    R.string.meal_macros,
                    portion.proteinG.toInt(),
                    portion.carbsG.toInt(),
                    portion.fatG.toInt(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }
    }
}
