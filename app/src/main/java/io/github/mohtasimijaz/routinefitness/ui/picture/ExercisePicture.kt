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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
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
import kotlin.math.min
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
        figure = colors.illustrationInk,
        farLimbs = lerp(colors.illustrationInk, colors.illustrationBackground, 0.38f),
        floor = colors.illustrationFloor,
        furniture = lerp(colors.illustrationFloor, colors.illustrationInk, 0.18f),
        equipment = colors.energy,
        arrow = colors.primary.copy(alpha = 0.75f),
    )

    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        // Reading the animation here redraws the picture without rebuilding the screen.
        val t = progress?.value?.let { cyclePosition(it, figure.hold) } ?: 0f
        drawFigure(figure, figure.start.towards(figure.end, t), palette)
    }
}

private class FigurePalette(
    val figure: Color,
    val farLimbs: Color,
    val floor: Color,
    val furniture: Color,
    val equipment: Color,
    val arrow: Color,
)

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

private fun DrawScope.drawFigure(figure: Figure, pose: Pose, palette: FigurePalette) {
    // Fit the 200 × 200 grid into the canvas, centred.
    val scale = min(size.width, size.height) / 200f
    val left = (size.width - 200f * scale) / 2
    val top = (size.height - 200f * scale) / 2
    fun p(x: Float, y: Float) = Offset(left + x * scale, top + y * scale)
    fun at(joint: Joint) = p(pose.x(joint), pose.y(joint))

    fun limb(width: Float, color: Color, vararg joints: Joint) {
        val path = Path().apply {
            val first = at(joints.first())
            moveTo(first.x, first.y)
            joints.drop(1).forEach { val o = at(it); lineTo(o.x, o.y) }
        }
        drawPath(path, color, style = Stroke(width = width * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // Floor
    drawLine(palette.floor, p(30f, 186f), p(176f, 186f), strokeWidth = 5f * scale, cap = StrokeCap.Round)

    // Furniture behind the figure
    figure.props.filterIsInstance<Prop.Block>().forEach { block ->
        drawRoundRect(
            color = palette.furniture,
            topLeft = p(block.x, block.y),
            size = Size(block.w * scale, block.h * scale),
            cornerRadius = CornerRadius(block.r * scale),
        )
    }
    figure.props.filterIsInstance<Prop.Disc>().forEach { disc ->
        drawCircle(palette.furniture, radius = disc.r * scale, center = p(disc.x, disc.y))
        drawCircle(palette.floor, radius = disc.r * 0.35f * scale, center = p(disc.x, disc.y))
    }
    if (Prop.Bench in figure.props) {
        fun bar(x: Float, y: Float, w: Float, h: Float, r: Float) = drawRoundRect(
            color = palette.furniture,
            topLeft = p(x, y),
            size = Size(w * scale, h * scale),
            cornerRadius = CornerRadius(r * scale),
        )
        bar(50f, 139f, 78f, 10f, 5f)
        bar(58f, 147f, 7f, 37f, 2f)
        bar(113f, 147f, 7f, 37f, 2f)
    }

    // Direction arrow
    figure.arrow?.let { arrow ->
        val down = if (arrow.toY > arrow.fromY) 1f else -1f
        val path = Path().apply {
            val a = p(arrow.x, arrow.fromY)
            val b = p(arrow.x, arrow.toY)
            moveTo(a.x, a.y)
            lineTo(b.x, b.y)
            fun head(y: Float, dir: Float) {
                val tip = p(arrow.x, y)
                moveTo(tip.x - 6 * scale, tip.y - 6 * scale * dir)
                lineTo(tip.x, tip.y)
                lineTo(tip.x + 6 * scale, tip.y - 6 * scale * dir)
            }
            head(arrow.toY, down)
            if (arrow.bothWays) head(arrow.fromY, -down)
        }
        drawPath(path, palette.arrow, style = Stroke(width = 3f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // Far side first, so the near side overlaps it. From the front, both sides are equal.
    val far = if (figure.frontView) palette.figure else palette.farLimbs
    limb(if (figure.frontView) 14f else 13f, far, Joint.Hip, Joint.FarKnee, Joint.FarAnkle, Joint.FarToe)
    limb(if (figure.frontView) 11f else 10f, far, Joint.Shoulder, Joint.FarElbow, Joint.FarWrist)
    limb(20f, palette.figure, Joint.Shoulder, Joint.Hip)
    limb(14f, palette.figure, Joint.Hip, Joint.Knee, Joint.Ankle, Joint.Toe)
    drawCircle(palette.figure, radius = 13.5f * scale, center = at(Joint.Head))

    // Bands, cables and ropes.
    val cord = Stroke(width = 3.5f * scale, cap = StrokeCap.Round)
    figure.props.filterIsInstance<Prop.Band>().forEach { band ->
        val end = band.toJoint?.let { at(it) } ?: p(band.x, band.y)
        drawLine(palette.equipment, at(band.joint), end, strokeWidth = cord.width, cap = StrokeCap.Round)
    }
    if (Prop.Rope in figure.props) {
        val a = at(Joint.Wrist)
        val b = at(Joint.FarWrist)
        // The curve's lowest point sits just under the feet.
        val lowest = p(0f, maxOf(pose.y(Joint.Toe), pose.y(Joint.FarToe)) + 3f).y
        val control = Offset((a.x + b.x) / 2 - 40f * scale, 2 * lowest - (a.y + b.y) / 2)
        val rope = Path().apply {
            moveTo(a.x, a.y)
            quadraticTo(control.x, control.y, b.x, b.y)
        }
        drawPath(rope, palette.equipment, style = cord)
    }

    // Equipment held in the hands, under the near arm.
    figure.props.filterIsInstance<Prop.Dumbbell>().forEach { db ->
        val c = p(pose.x(db.joint) + db.dx, pose.y(db.joint) + db.dy)
        translate(c.x, c.y) {
            rotate(db.angle, pivot = Offset.Zero) {
                fun part(x: Float, y: Float, w: Float, h: Float, r: Float) = drawRoundRect(
                    color = palette.equipment,
                    topLeft = Offset(x * scale, y * scale),
                    size = Size(w * scale, h * scale),
                    cornerRadius = CornerRadius(r * scale),
                )
                part(-17f, -3.5f, 34f, 7f, 3.5f)
                part(-19f, -11.5f, 9f, 23f, 3f)
                part(10f, -11.5f, 9f, 23f, 3f)
            }
        }
    }

    figure.props.filterIsInstance<Prop.Barbell>().forEach { bar ->
        val c = p(pose.x(bar.joint) + bar.dx, pose.y(bar.joint) + bar.dy)
        drawCircle(palette.equipment, radius = 13f * scale, center = c)
        drawCircle(palette.furniture, radius = 3.5f * scale, center = c)
    }

    limb(11f, palette.figure, Joint.Shoulder, Joint.Elbow, Joint.Wrist)
}

/** A still picture on the soft green background, for small thumbnails in lists. */
@Composable
fun ExerciseThumbnail(exercise: Exercise, modifier: Modifier = Modifier) {
    Box(modifier = modifier.background(RoutineFitnessTheme.colors.illustrationBackground)) {
        ExercisePicture(exercise, Modifier.fillMaxSize(), animate = false)
    }
}
