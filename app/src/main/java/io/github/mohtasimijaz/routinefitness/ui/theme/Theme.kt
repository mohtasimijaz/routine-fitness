package io.github.mohtasimijaz.routinefitness.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.i18n.AppLanguage

private val LocalRfColors = staticCompositionLocalOf { LightRfColors }

/** Corner radii from the design system: 12 chips · 16 buttons · 24 cards. */
val RfShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun RfColors.toMaterialScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primarySoft,
        onPrimaryContainer = primaryInk,
        inversePrimary = primaryInk,
        secondary = energy,
        onSecondary = if (isDark) onPrimary else ink,
        secondaryContainer = energySoft,
        onSecondaryContainer = energyInk,
        tertiary = fat,
        background = background,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceAlt,
        onSurfaceVariant = inkSecondary,
        surfaceTint = primary,
        surfaceBright = surface,
        surfaceDim = background,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surfaceAlt,
        outline = lineStrong,
        outlineVariant = line,
        error = nonVeg,
    )
}

/**
 * The app theme. Brand colours are fixed (no Android 12 "dynamic colour"),
 * so the app always looks like the approved design.
 */
@Composable
fun RoutineFitnessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    language: AppLanguage = AppLanguage.English,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkRfColors else LightRfColors
    val typography = if (language == AppLanguage.Urdu) UrduTypography else EnglishTypography
    CompositionLocalProvider(LocalRfColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toMaterialScheme(),
            typography = typography,
            shapes = RfShapes,
            content = content,
        )
    }
}

/** Shortcut for screens: `RoutineFitnessTheme.colors.primary`. */
object RoutineFitnessTheme {
    val colors: RfColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRfColors.current
}
