package io.github.mohtasimijaz.routinefitness.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Routine Fitness colour tokens: "Sunset warm" (chosen 23 Nov 2026, replacing Graphite Pro).
 * Warm cream pages, brick-red big cards with a gold button, a coral action colour, and one colour
 * per area: workout (coral), walking (rose), food (amber), meal times, protein (teal) / carbs / fat.
 * Every text colour meets WCAG AA (4.5:1) on the background it is used on (see ThemeContrastTest).
 * Screens read these through [RoutineFitnessTheme.colors]; Material components get the same values
 * through the mapped Material 3 colour scheme.
 */
@Immutable
data class RfColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkDisabled: Color,
    val line: Color,
    val lineStrong: Color,
    /** The action colour: buttons, selected answers, ticks. */
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    /** Action colour dark enough for text on light backgrounds (and light enough on dark). */
    val primaryInk: Color,
    val energy: Color,
    val energySoft: Color,
    val energyInk: Color,
    /** The big cards (today's workout, plan ready, meal portion): a brick-red gradient. */
    val heroBackground: Color,
    val heroBackgroundEnd: Color,
    val heroContent: Color,
    val heroSubtle: Color,
    val heroButton: Color,
    val heroButtonContent: Color,
    val illustrationBackground: Color,
    val illustrationInk: Color,
    val illustrationFloor: Color,
    val veg: Color,
    val nonVeg: Color,
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    /** Walking card: light tint, icon tile, text on the tint. */
    val walk: Color,
    val walkSoft: Color,
    val walkInk: Color,
    /** Food card: light tint, icon tile, text on the tint. */
    val food: Color,
    val foodSoft: Color,
    val foodInk: Color,
    /** Meal-time tags: background and text. */
    val breakfastSoft: Color,
    val breakfastInk: Color,
    val lunchSoft: Color,
    val lunchInk: Color,
    val dinnerSoft: Color,
    val dinnerInk: Color,
    val snackSoft: Color,
    val snackInk: Color,
) {
    /** Gradient for the big cards. */
    val heroBrush: Brush get() = Brush.linearGradient(listOf(heroBackground, heroBackgroundEnd))
}

val LightRfColors = RfColors(
    isDark = false,
    background = Color(0xFFFFF8F2),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFFBEEE4),
    ink = Color(0xFF2A1810),
    inkSecondary = Color(0xFF6B5045),
    inkDisabled = Color(0xFF806457),
    line = Color(0xFFF1E1D6),
    lineStrong = Color(0xFFE0C8B9),
    primary = Color(0xFFE0663A),
    onPrimary = Color(0xFF2A0D03),
    primarySoft = Color(0xFFFCE4D8),
    primaryInk = Color(0xFFA83D16),
    energy = Color(0xFFE8A33A),
    energySoft = Color(0xFFFDF0D5),
    energyInk = Color(0xFF8A4B05),
    heroBackground = Color(0xFF712B13),
    heroBackgroundEnd = Color(0xFF8C3A1B),
    heroContent = Color(0xFFFFFFFF),
    heroSubtle = Color(0xFFF8D2C2),
    heroButton = Color(0xFFFAC775),
    heroButtonContent = Color(0xFF412402),
    illustrationBackground = Color(0xFFFBEDE3),
    illustrationInk = Color(0xFF2A1810),
    illustrationFloor = Color(0xFFEBD3C3),
    veg = Color(0xFF15803D),
    nonVeg = Color(0xFFB4412A),
    protein = Color(0xFF0E7C6B),
    carbs = Color(0xFFC27C12),
    fat = Color(0xFF7569D6),
    walk = Color(0xFFC94775),
    walkSoft = Color(0xFFFCEAF1),
    walkInk = Color(0xFF8A2A4E),
    food = Color(0xFFB06E12),
    foodSoft = Color(0xFFFBEFDC),
    foodInk = Color(0xFF774306),
    breakfastSoft = Color(0xFFFDF0D2),
    breakfastInk = Color(0xFF7A4A06),
    lunchSoft = Color(0xFFDDF3EC),
    lunchInk = Color(0xFF0B5C4D),
    dinnerSoft = Color(0xFFECE9FC),
    dinnerInk = Color(0xFF4B3FA8),
    snackSoft = Color(0xFFFCE4EC),
    snackInk = Color(0xFF8A2A4E),
)

val DarkRfColors = RfColors(
    isDark = true,
    background = Color(0xFF1A0F0A),
    surface = Color(0xFF261811),
    surfaceAlt = Color(0xFF32211A),
    ink = Color(0xFFF8EEE7),
    inkSecondary = Color(0xFFD3BEB2),
    inkDisabled = Color(0xFFA88F82),
    line = Color(0xFF3B2920),
    lineStrong = Color(0xFF56402F),
    primary = Color(0xFFF0997B),
    onPrimary = Color(0xFF3A1206),
    primarySoft = Color(0xFF4A2214),
    primaryInk = Color(0xFFF8C9B6),
    energy = Color(0xFFEFA537),
    energySoft = Color(0xFF3D2A10),
    energyInk = Color(0xFFFAC775),
    heroBackground = Color(0xFF7A2F15),
    heroBackgroundEnd = Color(0xFF5E2410),
    heroContent = Color(0xFFFFFFFF),
    heroSubtle = Color(0xFFF8D2C2),
    heroButton = Color(0xFFFAC775),
    heroButtonContent = Color(0xFF412402),
    illustrationBackground = Color(0xFF3A2419),
    illustrationInk = Color(0xFFF8EEE7),
    illustrationFloor = Color(0xFF5A3E30),
    veg = Color(0xFF4ADE80),
    nonVeg = Color(0xFFF08C74),
    protein = Color(0xFF5DCAA5),
    carbs = Color(0xFFEFA537),
    fat = Color(0xFFAFA9EC),
    walk = Color(0xFFE07AA0),
    walkSoft = Color(0xFF3D1828),
    walkInk = Color(0xFFF6C6D7),
    food = Color(0xFFE0962E),
    foodSoft = Color(0xFF3A2711),
    foodInk = Color(0xFFFAC775),
    breakfastSoft = Color(0xFF3D2E12),
    breakfastInk = Color(0xFFF5C86A),
    lunchSoft = Color(0xFF10302B),
    lunchInk = Color(0xFF9FE1CB),
    dinnerSoft = Color(0xFF2A2147),
    dinnerInk = Color(0xFFC9C1FB),
    snackSoft = Color(0xFF3D1828),
    snackInk = Color(0xFFF6C6D7),
)
