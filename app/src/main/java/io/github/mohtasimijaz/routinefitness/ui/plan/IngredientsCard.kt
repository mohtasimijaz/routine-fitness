package io.github.mohtasimijaz.routinefitness.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.library.AmountUnit
import io.github.mohtasimijaz.routinefitness.data.library.Ingredient
import io.github.mohtasimijaz.routinefitness.data.library.MealRecipes
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import kotlin.math.roundToInt

/**
 * What to eat for this meal at the user's portion size: every ingredient with its amount,
 * so the calories in the plan are what actually ends up on the plate.
 */
@Composable
fun IngredientsCard(mealId: String, quarters: Int, modifier: Modifier = Modifier) {
    val items = MealRecipes.forMeal(mealId)
    if (items.isEmpty()) return
    val colors = RoutineFitnessTheme.colors
    val factor = quarters / 4f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.meal_ingredients_title),
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
        )
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = colors.line)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(item.food.nameRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = amountText(item, factor),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryInk,
                    textAlign = TextAlign.End,
                )
            }
        }
        Text(
            text = stringResource(R.string.meal_ingredients_note),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary,
        )
    }
}

/** "150 g · about 1 cup", "2 tsp", "× 1½" … for the user's portion. */
@Composable
private fun amountText(item: Ingredient, factor: Float): String {
    val grams = item.grams * factor
    val food = item.food
    return when (food.unit) {
        AmountUnit.Piece -> "× " + halves(grams / food.unitGrams)
        AmountUnit.Teaspoon -> stringResource(R.string.unit_tsp, halves(grams / food.unitGrams))
        AmountUnit.Tablespoon -> stringResource(R.string.unit_tbsp, halves(grams / food.unitGrams))
        AmountUnit.Millilitres -> stringResource(R.string.unit_ml, roundTo(grams / food.unitGrams, 10).toString())
        AmountUnit.Grams -> {
            val text = stringResource(R.string.amount_grams, roundTo(grams, if (grams < 30) 1 else 5).toString())
            val cups = food.cupGrams?.let { quarterCups(grams / it) }
            if (cups != null) text + " · " + stringResource(R.string.unit_cups, cups) else text
        }
    }
}

private fun roundTo(value: Float, step: Int): Int = ((value / step).roundToInt() * step).coerceAtLeast(step)

/** Nearest half: "1", "1½", "½" (never less than ½). */
internal fun halves(count: Float): String {
    val h = (count * 2).roundToInt().coerceAtLeast(1)
    val whole = h / 2
    return when {
        h % 2 == 0 -> "$whole"
        whole == 0 -> "½"
        else -> "$whole½"
    }
}

/** Nearest quarter cup, or null below ¼ cup. */
internal fun quarterCups(cups: Float): String? {
    val q = (cups * 4).roundToInt()
    if (q < 1) return null
    return portionText(q)
}
