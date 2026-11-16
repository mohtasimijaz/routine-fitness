package io.github.mohtasimijaz.routinefitness.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mohtasimijaz.routinefitness.R

/*
 * Both fonts are variable fonts (one file, many weights), bundled in res/font
 * so the app looks right offline. Licences: assets/licenses (SIL OFL 1.1).
 */

@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: Int) = Font(
    resId = R.font.plus_jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

@OptIn(ExperimentalTextApi::class)
private fun nastaliq(weight: Int) = Font(
    resId = R.font.noto_nastaliq_urdu,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Latin text: Plus Jakarta Sans, 400–800. */
val PlusJakartaSans = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700), jakarta(800))

/** Urdu text: Noto Nastaliq Urdu, 400–700 (heavier requests use 700). */
val NotoNastaliqUrdu = FontFamily(nastaliq(400), nastaliq(500), nastaliq(600), nastaliq(700))

private fun style(
    family: FontFamily,
    weight: Int,
    size: Int,
    lineHeight: Int,
    letterSpacing: TextUnit = 0.sp,
) = TextStyle(
    fontFamily = family,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing,
)

/** English type scale (design system: Display 32 · Title 24 · Heading 18 · Body 16 · Label 14 · Caption 12). */
val EnglishTypography = Typography(
    displaySmall = style(PlusJakartaSans, 800, 32, 40, (-0.02).em),
    headlineMedium = style(PlusJakartaSans, 800, 28, 36, (-0.02).em),
    headlineSmall = style(PlusJakartaSans, 800, 24, 32, (-0.01).em),
    titleLarge = style(PlusJakartaSans, 800, 22, 28),
    titleMedium = style(PlusJakartaSans, 700, 18, 26),
    titleSmall = style(PlusJakartaSans, 700, 16, 22),
    bodyLarge = style(PlusJakartaSans, 500, 16, 24),
    bodyMedium = style(PlusJakartaSans, 500, 15, 22),
    bodySmall = style(PlusJakartaSans, 600, 13, 19),
    labelLarge = style(PlusJakartaSans, 700, 15, 20),
    labelMedium = style(PlusJakartaSans, 700, 13, 18),
    labelSmall = style(PlusJakartaSans, 700, 12, 16),
)

/**
 * Urdu type scale. Nastaliq script is tall and slanted, so it needs about
 * 2.3× the line height of Latin text to avoid clipping.
 */
val UrduTypography = Typography(
    displaySmall = style(NotoNastaliqUrdu, 700, 28, 66),
    headlineMedium = style(NotoNastaliqUrdu, 700, 26, 60),
    headlineSmall = style(NotoNastaliqUrdu, 700, 22, 52),
    titleLarge = style(NotoNastaliqUrdu, 700, 20, 46),
    titleMedium = style(NotoNastaliqUrdu, 600, 18, 42),
    titleSmall = style(NotoNastaliqUrdu, 600, 16, 38),
    bodyLarge = style(NotoNastaliqUrdu, 400, 16, 38),
    bodyMedium = style(NotoNastaliqUrdu, 400, 15, 34),
    bodySmall = style(NotoNastaliqUrdu, 500, 13, 30),
    labelLarge = style(NotoNastaliqUrdu, 600, 15, 34),
    labelMedium = style(NotoNastaliqUrdu, 600, 13, 30),
    labelSmall = style(NotoNastaliqUrdu, 600, 12, 26),
)
