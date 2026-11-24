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

    val ArrowForward: ImageVector by lazy {
        strokeIcon("ArrowForward", "M5 12h14M13 6l6 6-6 6", strokeWidth = 2.2f, autoMirror = true)
    }

    val ChevronForward: ImageVector by lazy {
        strokeIcon("ChevronForward", "M9.5 5.5 16 12l-6.5 6.5", strokeWidth = 2f, autoMirror = true)
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check", "M5.5 12.5l4.2 4.2L18.5 7.8", strokeWidth = 2.4f)
    }

    val Plus: ImageVector by lazy {
        strokeIcon("Plus", "M6 12h12M12 6v12", strokeWidth = 2.2f)
    }

    val Minus: ImageVector by lazy {
        strokeIcon("Minus", "M6 12h12", strokeWidth = 2.2f)
    }

    val Person: ImageVector by lazy {
        strokeIcon(
            "Person",
            "M12 12a4 4 0 1 0 0-8a4 4 0 1 0 0 8z",
            "M4.5 20.5c.8-3.6 3.8-6 7.5-6s6.7 2.4 7.5 6",
        )
    }

    val Bell: ImageVector by lazy {
        strokeIcon("Bell", "M6 16.5V11a6 6 0 0 1 12 0v5.5l1.5 2h-15z", "M10 20.5a2 2 0 0 0 4 0")
    }

    /** Goal: lose weight. */
    val TrendDown: ImageVector by lazy {
        strokeIcon("TrendDown", "M3.5 7.5l6 6 4-4 7 7", "M15.5 16.5h5v-5")
    }

    /** Goal: stay fit. */
    val Heart: ImageVector by lazy {
        strokeIcon("Heart", "M12 20.5 4.9 13.3a4.6 4.6 0 0 1 6.5-6.5l.6.6.6-.6a4.6 4.6 0 0 1 6.5 6.5z")
    }

    /** Training place: both home and gym. */
    val Switch: ImageVector by lazy {
        strokeIcon("Switch", "M7 4.5 3.5 8 7 11.5M3.5 8h13", "M17 12.5l3.5 3.5-3.5 3.5M20.5 16h-13")
    }

    /** Diet: vegetarian. */
    val Leaf: ImageVector by lazy {
        strokeIcon("Leaf", "M5 19c0-8 5.5-13.5 14.5-14.5C19 13.5 13.5 19 5 19z", "M5 19l8-8")
    }

    /** Diet: vegetarian plus eggs. */
    val Egg: ImageVector by lazy {
        strokeIcon("Egg", "M12 3.5c3.6 0 6.5 5.4 6.5 9.6a6.5 6.5 0 0 1-13 0C5.5 8.9 8.4 3.5 12 3.5z")
    }

    /** Diet: non-vegetarian. */
    val Drumstick: ImageVector by lazy {
        strokeIcon(
            "Drumstick",
            "M9.5 9a5.5 5.5 0 1 0 11 0a5.5 5.5 0 1 0-11 0z",
            "M11.1 12.9 6.7 17.3",
            "M3.3 18.7a2 2 0 1 0 4 0a2 2 0 1 0-4 0z",
        )
    }

    /** Food style: Pakistani (a handi with its lid). */
    val Handi: ImageVector by lazy {
        strokeIcon(
            "Handi",
            "M4.5 11h15c0 4.7-3.4 8.5-7.5 8.5S4.5 15.7 4.5 11z",
            "M7 11a5 3.5 0 0 1 10 0",
            "M12 7.5V6",
        )
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close", "M6 6l12 12M18 6 6 18", strokeWidth = 2.2f)
    }

    val SoundOn: ImageVector by lazy {
        strokeIcon("SoundOn", "M4 9.5h3.5L12 5.5v13l-4.5-4H4z", "M15.5 9a4 4 0 0 1 0 6M18 6.5a7.5 7.5 0 0 1 0 11")
    }

    val SoundOff: ImageVector by lazy {
        strokeIcon("SoundOff", "M4 9.5h3.5L12 5.5v13l-4.5-4H4z", "M16 9.5l5 5M21 9.5l-5 5")
    }

    /** A person walking (faces the reading direction). */
    val Walk: ImageVector by lazy {
        strokeIcon(
            "Walk",
            "M15 4.5a1.8 1.8 0 1 1-3.6 0 1.8 1.8 0 0 1 3.6 0z",
            "M9 21l2.6-6 3 3v3M6.8 12.3l3.6-3.4 4 1.2 2 3 3 1M11.6 15l-1.2-4.6",
            autoMirror = true,
        )
    }

    /** Badge: a medal with two ribbons. */
    val Award: ImageVector by lazy {
        strokeIcon("Award", "M12 3a6 6 0 1 1 0 12 6 6 0 0 1 0-12z", "M8.6 13.9 7.2 21l4.8-2.6 4.8 2.6-1.4-7.1")
    }

    /** A badge not earned yet. */
    val Lock: ImageVector by lazy {
        strokeIcon(
            "Lock",
            "M6.5 11h11a1.5 1.5 0 0 1 1.5 1.5v7a1.5 1.5 0 0 1-1.5 1.5h-11A1.5 1.5 0 0 1 5 19.5v-7A1.5 1.5 0 0 1 6.5 11z",
            "M8 11V8a4 4 0 0 1 8 0v3",
        )
    }

    val Share: ImageVector by lazy {
        strokeIcon(
            "Share",
            "M18 3.5a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5zM6 9.5a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5zM18 15.5a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5z",
            "M8.2 10.8l7.6-4.1M8.2 13.2l7.6 4.1",
        )
    }

    val Clock: ImageVector by lazy {
        strokeIcon("Clock", "M12 3.5a8.5 8.5 0 1 1 0 17 8.5 8.5 0 0 1 0-17z", "M12 7.5V12l3 2")
    }

    /** Streak: a flame with a small inner flame. */
    val Flame: ImageVector by lazy {
        strokeIcon(
            "Flame",
            "M12 3c.6 3.2-2.6 4.8-2.6 8.2 0 0-1.6-.7-1.9-2.6C6.3 10 5.5 12 5.5 14.2a6.5 6.5 0 0 0 13 0C18.5 9.6 15 7.4 12 3z",
            "M12 20.7a2.8 2.8 0 0 1-2.8-2.8c0-1.8 1.5-2.8 2.8-4.3 1.3 1.5 2.8 2.5 2.8 4.3a2.8 2.8 0 0 1-2.8 2.8z",
        )
    }

    val Play: ImageVector by lazy {
        strokeIcon("Play", "M8 5.5v13l10-6.5z", strokeWidth = 2.2f)
    }

    val Pause: ImageVector by lazy {
        strokeIcon("Pause", "M8.5 5.5v13M15.5 5.5v13", strokeWidth = 2.6f)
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
