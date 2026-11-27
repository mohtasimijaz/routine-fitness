package io.github.mohtasimijaz.routinefitness.ui.theme

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.LayoutDirection

/** The big-card look: the three-colour gradient plus its soft glows. */
fun Modifier.heroSurface(colors: RfColors): Modifier = background(colors.heroBrush).heroGlow(colors)

/**
 * Only the soft glows of the big cards (a white sheen at the top-start in light mode, colour glows
 * at the end side in dark mode). Used on top of a photo, where the gradient sits underneath.
 */
fun Modifier.heroGlow(colors: RfColors): Modifier = drawBehind {
    if (size.minDimension <= 0f) return@drawBehind
    val startX = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width
    val endX = size.width - startX
    val reach = maxOf(size.width, size.height)
    glow(colors.heroGlowStart, Offset(startX, 0f), reach * 0.9f)
    glow(colors.heroGlowEnd, Offset(endX, 0f), reach * 0.9f)
    glow(colors.heroGlowBottom, Offset(endX + (startX - endX) * 0.2f, size.height), reach * 0.8f)
}

/** A faint colour glow at the top of a page. */
fun Modifier.pageGlow(colors: RfColors): Modifier = drawBehind {
    if (size.minDimension <= 0f) return@drawBehind
    glow(colors.pageGlow, Offset(size.width / 2f, 0f), size.width * 0.9f)
}

private fun DrawScope.glow(color: Color, center: Offset, radius: Float) {
    if (color.alpha <= 0f) return
    drawRect(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = center, radius = radius))
}
