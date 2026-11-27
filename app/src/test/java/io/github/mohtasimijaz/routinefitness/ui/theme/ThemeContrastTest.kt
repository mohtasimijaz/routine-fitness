package io.github.mohtasimijaz.routinefitness.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every text colour must be easy to read on the colour it sits on (WCAG AA), in light and dark. */
class ThemeContrastTest {

    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = listOf(a.luminance().toDouble(), b.luminance().toDouble()).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }

    /** Text: at least 4.5 : 1. */
    private fun textPairs(c: RfColors) = listOf(
        "ink / background" to (c.ink to c.background),
        "ink / surface" to (c.ink to c.surface),
        "ink / surfaceAlt" to (c.ink to c.surfaceAlt),
        "inkSecondary / surface" to (c.inkSecondary to c.surface),
        "inkSecondary / background" to (c.inkSecondary to c.background),
        "inkSecondary / surfaceAlt" to (c.inkSecondary to c.surfaceAlt),
        "inkSecondary / walkSoft" to (c.inkSecondary to c.walkSoft),
        "inkSecondary / foodSoft" to (c.inkSecondary to c.foodSoft),
        "primaryInk / primarySoft" to (c.primaryInk to c.primarySoft),
        "primaryInk / surface" to (c.primaryInk to c.surface),
        "onPrimary / primary" to (c.onPrimary to c.primary),
        "energyInk / energySoft" to (c.energyInk to c.energySoft),
        "heroContent / hero" to (c.heroContent to c.heroBackground),
        "heroContent / hero end" to (c.heroContent to c.heroBackgroundEnd),
        "heroSubtle / hero" to (c.heroSubtle to c.heroBackground),
        "heroSubtle / hero end" to (c.heroSubtle to c.heroBackgroundEnd),
        "heroContent / hero middle" to (c.heroContent to c.heroMid),
        "heroSubtle / hero middle" to (c.heroSubtle to c.heroMid),
        "heroButtonContent / heroButton" to (c.heroButtonContent to c.heroButton),
        "walkInk / walkSoft" to (c.walkInk to c.walkSoft),
        "foodInk / foodSoft" to (c.foodInk to c.foodSoft),
        "breakfast tag" to (c.breakfastInk to c.breakfastSoft),
        "lunch tag" to (c.lunchInk to c.lunchSoft),
        "dinner tag" to (c.dinnerInk to c.dinnerSoft),
        "snack tag" to (c.snackInk to c.snackSoft),
        "walk done button" to ((if (c.isDark) c.background else c.surface) to c.walk),
    )

    /** Rings, ticks and icon tiles: at least 3 : 1 (WCAG non-text contrast). */
    private fun graphicPairs(c: RfColors) = listOf(
        "primary ring / surface" to (c.primary to c.surface),
        "walk ring / surface" to (c.walk to c.surface),
        "food ring / surface" to (c.food to c.surface),
        "protein / surface" to (c.protein to c.surface),
        "carbs / surface" to (c.carbs to c.surface),
        "fat / surface" to (c.fat to c.surface),
        "area icon / walk tile" to ((if (c.isDark) c.background else Color.White) to c.walk),
        "area icon / food tile" to ((if (c.isDark) c.background else Color.White) to c.food),
    )

    @Test
    fun `light and dark colours are readable`() {
        val failures = listOf(LightRfColors, DarkRfColors).flatMap { colors ->
            val mode = if (colors.isDark) "dark" else "light"
            textPairs(colors).filter { (_, pair) -> contrast(pair.first, pair.second) < 4.5 }.map { "$mode text ${it.first}" } +
                graphicPairs(colors).filter { (_, pair) -> contrast(pair.first, pair.second) < 3.0 }.map { "$mode graphic ${it.first}" }
        }
        assertTrue("Too little contrast:\n" + failures.joinToString("\n"), failures.isEmpty())
    }
}
