package io.github.mohtasimijaz.routinefitness.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The app's own icon set (design system: 24 px grid, 1.9 stroke, rounded ends).
 * Drawn in black and recoloured by `Icon(tint = …)`.
 * Icons that point in a direction use autoMirror, so they flip in Urdu (RTL).
 */
object RfIcons {

    val Today: ImageVector by lazy {
        strokeIcon("Today", "M3.5 10.5 12 3.5l8.5 7V19a1.5 1.5 0 0 1-1.5 1.5h-4v-6h-6v6H5A1.5 1.5 0 0 1 3.5 19z")
    }

    val Plan: ImageVector by lazy {
        strokeIcon(
            "Plan",
            "M6 5h12a2.5 2.5 0 0 1 2.5 2.5v10.5a2.5 2.5 0 0 1-2.5 2.5H6a2.5 2.5 0 0 1-2.5-2.5V7.5A2.5 2.5 0 0 1 6 5z",
            "M3.5 10h17M8 3v4M16 3v4",
        )
    }

    val Diet: ImageVector by lazy {
        strokeIcon("Diet", "M6 3v6.5a2.5 2.5 0 0 0 5 0V3M8.5 12v9M17.5 21V3c-2.2 1.2-3.5 4-3.5 7.5 0 2 1.2 3 3.5 3")
    }

    val Progress: ImageVector by lazy {
        strokeIcon("Progress", "M3.5 3.5v17h17M7.5 15l4-4.5 3 3 5.5-6.5")
    }

    val Settings: ImageVector by lazy {
        strokeIcon(
            "Settings",
            "M4 7h9M17 7h3M4 12h3M11 12h9M4 17h11M19 17h1",
            "M13 7a2 2 0 1 0 4 0a2 2 0 1 0-4 0z",
            "M7 12a2 2 0 1 0 4 0a2 2 0 1 0-4 0z",
            "M15 17a2 2 0 1 0 4 0a2 2 0 1 0-4 0z",
        )
    }

    val Back: ImageVector by lazy {
        strokeIcon("Back", "M15 5.5 8.5 12l6.5 6.5", strokeWidth = 2f, autoMirror = true)
    }

    val Language: ImageVector by lazy {
        strokeIcon(
            "Language",
            "M12 3.5a8.5 8.5 0 1 0 0 17a8.5 8.5 0 1 0 0-17z",
            "M3.5 12h17",
            "M12 3.5c2.3 2.3 3.5 5.2 3.5 8.5s-1.2 6.2-3.5 8.5c-2.3-2.3-3.5-5.2-3.5-8.5s1.2-6.2 3.5-8.5z",
        )
    }

    val Appearance: ImageVector by lazy {
        strokeIcon(
            "Appearance",
            "M12 3.5a8.5 8.5 0 1 0 0 17a8.5 8.5 0 1 0 0-17z",
            "M12 3.5v17",
            "M12 7.5h4.5M12 11.5h5.5M12 15.5h4.5",
        )
    }

    val Workout: ImageVector by lazy {
        strokeIcon("Workout", "M6.5 7.5v9M3.5 10v4M17.5 7.5v9M20.5 10v4M6.5 12h11")
    }

    private fun strokeIcon(
        name: String,
        vararg paths: String,
        strokeWidth: Float = 1.9f,
        autoMirror: Boolean = false,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).apply {
        paths.forEach { pathData ->
            addPath(
                pathData = addPathNodes(pathData),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
}
