package io.github.mohtasimijaz.routinefitness.ui.picture

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.mohtasimijaz.routinefitness.data.library.Exercise
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow

private const val MOVE_CYCLE_MS = 2800
private const val HOLD_CYCLE_MS = 3200

/**
 * The exercise's picture, drawn in the app's colours (light and dark).
 * It moves between the start and end position unless [animate] is false
 * or the phone's "remove animations" setting is on.
 * Exercises without a picture yet show the dumbbell icon.
 */
@Composable
fun ExercisePicture(exercise: Exercise, modifier: Modifier = Modifier, animate: Boolean = true) {
    val colors = RoutineFitnessTheme.colors
    val figure = ExerciseFigures.forExercise(exercise.id)
    val description = stringResource(exercise.nameRes)

    if (figure == null) {
        Box(modifier = modifier.semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = RfIcons.Workout,
                contentDescription = null,
                tint = colors.illustrationInk.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(0.4f),
            )
        }
        return
    }

    val context = LocalContext.current
    val systemAllowsMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
    val progress: State<Float>? = if (animate && systemAllowsMotion) {
        rememberInfiniteTransition(label = "exercisePicture").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (figure.hold) HOLD_CYCLE_MS else MOVE_CYCLE_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "exercisePictureCycle",
        )
    } else {
        null
    }

    val palette = FigurePalette(
        floor = colors.illustrationFloor,
        furniture = lerp(colors.illustrationFloor, colors.illustrationInk, 0.18f),
        arrow = colors.primary.copy(alpha = 0.75f),
    )

    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        // Reading the animation here redraws the picture without rebuilding the screen.
        val t = progress?.value?.let { cyclePosition(it, figure.hold) } ?: 0f
        drawFigure(figure, figure.start.towards(figure.end, t), palette)
    }
}

/** 0 = start pose, 1 = end pose. Moves hold briefly at each end; holds "breathe" gently. */
private fun cyclePosition(raw: Float, hold: Boolean): Float {
    if (hold) return ((1 - cos(raw * 2 * PI)) / 2).toFloat()
    fun ease(x: Float): Float = if (x < 0.5f) 4 * x * x * x else 1 - (-2 * x + 2).toDouble().pow(3.0).toFloat() / 2
    return when {
        raw < 0.15f -> 0f
        raw < 0.5f -> ease((raw - 0.15f) / 0.35f)
        raw < 0.65f -> 1f
        else -> 1 - ease((raw - 0.65f) / 0.35f)
    }
}

/** A still picture on the soft green background, for small thumbnails in lists. */
@Composable
fun ExerciseThumbnail(exercise: Exercise, modifier: Modifier = Modifier) {
    Box(modifier = modifier.background(RoutineFitnessTheme.colors.illustrationBackground)) {
        ExercisePicture(exercise, Modifier.fillMaxSize(), animate = false)
    }
}
