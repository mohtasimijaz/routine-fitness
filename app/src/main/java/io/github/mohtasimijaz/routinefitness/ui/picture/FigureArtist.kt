package io.github.mohtasimijaz.routinefitness.ui.picture

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

/** Colours that follow the app theme (floor, furniture, arrow). The person keeps the same colours in light and dark. */
internal class FigurePalette(
    val floor: Color,
    val furniture: Color,
    val arrow: Color,
)

/**
 * Draws one pose of a figure in the "3D look" style: muscle-shaped limbs with rounded shading,
 * a shine along the lit side, shadows where parts overlap, sportswear and trainers.
 * Same drawing rules as notes/design/figures/realistic_template.html (the approved sample).
 */
internal fun DrawScope.drawFigure(figure: Figure, pose: Pose, palette: FigurePalette) {
    FigureArtist(this, figure, pose, palette).draw()
}

/** The person's colours (the same in light and dark mode, like a photo). */
private object Look {
    val skin = Color(0xFFEFC4A1)
    val hair = Color(0xFF2A201B)
    val shirt = Color(0xFF2F6FB0)
    val pants = Color(0xFF2A2F37)
    val shoe = Color(0xFF30353C)
    val sole = Color(0xFFF3F4F1)
    val accent = Color(0xFFF29D38)
    val eye = Color(0xFF1B1714)
    val shadow = Color(0xFF06100C)
    val floorShadow = Color(0xFF0B1410)
    val band = Color(0xFFE2573B)
    val rope = Color(0xFF2B2F35)
}

/** A point on the 200 × 200 picture grid. */
private data class V(val x: Float, val y: Float) {
    operator fun plus(o: V) = V(x + o.x, y + o.y)
    operator fun minus(o: V) = V(x - o.x, y - o.y)
    operator fun times(k: Float) = V(x * k, y * k)
    infix fun dot(o: V) = x * o.x + y * o.y
    val length: Float get() = hypot(x, y)
    fun unit(): V = length.let { if (it < 1e-4f) V(0f, 0f) else V(x / it, y / it) }
    fun perp() = V(-y, x)
}

private fun mix(a: V, b: V, t: Float) = V(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
private fun Color.mixWith(o: Color, t: Float) =
    Color(red + (o.red - red) * t, green + (o.green - green) * t, blue + (o.blue - blue) * t, alpha)
private fun Color.darker(t: Float) = mixWith(Color.Black, t)
private fun Color.lighter(t: Float) = mixWith(Color.White, t)

private val LIGHT = V(-0.45f, -1f).unit()
private val SHADOW_SHIFT = LIGHT * -2.4f
private const val HEAD_SIZE = 0.9f // head vs. body: about 1 : 7, like an adult

/** Half-width of a body part at position t along its bone (0 = first joint, 1 = second), front and back. */
private class Key(val t: Float, val front: Float, val back: Float)

private fun widthAt(keys: List<Key>, t: Float, front: Boolean): Float {
    fun w(k: Key) = if (front) k.front else k.back
    if (t <= keys.first().t) return w(keys.first())
    for (i in 1 until keys.size) {
        if (t <= keys[i].t) {
            val k = (t - keys[i - 1].t) / (keys[i].t - keys[i - 1].t)
            val s = ((1 - cos(k * PI)) / 2).toFloat()
            return w(keys[i - 1]) + (w(keys[i]) - w(keys[i - 1])) * s
        }
    }
    return w(keys.last())
}

private fun slice(keys: List<Key>, a: Float, b: Float, grow: Float = 0f): List<Key> {
    fun at(t: Float) = Key(t, widthAt(keys, t, true) + grow, widthAt(keys, t, false) + grow)
    return listOf(at(a)) + keys.filter { it.t > a && it.t < b }.map { Key(it.t, it.front + grow, it.back + grow) } + listOf(at(b))
}

private fun keys(vararg v: Float): List<Key> = v.toList().chunked(3).map { Key(it[0], it[1], it[2]) }

private object Profiles {
    val torso = keys(-0.12f, 7.6f, 10.4f, 0.05f, 8.6f, 11.6f, 0.3f, 8.2f, 9.0f, 0.5f, 9.0f, 8.7f, 0.72f, 11.8f, 10.0f, 0.9f, 10.6f, 10.4f, 1.08f, 6.8f, 8.0f)
    val torsoFront = keys(-0.12f, 10.4f, 10.4f, 0.05f, 11.8f, 11.8f, 0.32f, 10.4f, 10.4f, 0.55f, 11.4f, 11.4f, 0.78f, 13.8f, 13.8f, 0.93f, 14.8f, 14.8f, 1.06f, 11.6f, 11.6f)
    val upperArm = keys(-0.05f, 6.3f, 6.5f, 0.3f, 6.2f, 6.2f, 0.55f, 6.3f, 5.5f, 0.85f, 4.6f, 4.5f, 1.04f, 4.1f, 4.1f)
    val upperArmFront = keys(-0.05f, 5.5f, 5.5f, 0.3f, 5.4f, 5.4f, 0.55f, 5.1f, 5.1f, 0.85f, 4.0f, 4.0f, 1.04f, 3.7f, 3.7f)
    val forearm = keys(-0.04f, 4.3f, 4.1f, 0.25f, 5.0f, 4.6f, 0.7f, 3.6f, 3.4f, 1.0f, 2.8f, 2.8f)
    val thigh = keys(-0.08f, 7.8f, 8.8f, 0.3f, 8.7f, 8.0f, 0.7f, 7.0f, 6.4f, 1.02f, 5.6f, 5.4f)
    val thighFront = keys(-0.08f, 7.0f, 7.0f, 0.3f, 7.3f, 7.3f, 0.7f, 6.1f, 6.1f, 1.02f, 5.1f, 5.1f)
    val shinInPants = keys(-0.03f, 5.8f, 5.7f, 0.3f, 5.5f, 6.6f, 0.75f, 4.6f, 4.9f, 0.9f, 4.0f, 4.1f, 1.02f, 3.9f, 3.9f)
    val neck = keys(0f, 5.8f, 5.8f, 1f, 4.9f, 4.9f)
}

/** A muscle-shaped outline around a bone, plus the two side rails (for the shine line). */
private class Segment(val pts: List<V>, val plus: List<V>, val minus: List<V>, val mid: V, val n: V, val wmax: Float)

/** frontSign: which side of the bone is the front (+1 / -1), or 0 to make both sides the same. */
private fun segment(a: V, b: V, profile: List<Key>, frontSign: Int): Segment {
    val d = b - a
    val u = d.unit()
    val n = u.perp()
    val t0 = profile.first().t
    val t1 = profile.last().t
    fun w(t: Float, side: Int): Float {
        val f = widthAt(profile, t, true)
        val k = widthAt(profile, t, false)
        return if (frontSign == 0) (f + k) / 2 else if (side == frontSign) f else k
    }
    val plus = ArrayList<V>()
    val minus = ArrayList<V>()
    val steps = 14
    for (i in 0..steps) {
        val t = t0 + (t1 - t0) * i / steps
        val c = a + d * t
        plus += c + n * w(t, 1)
        minus += c + n * -w(t, -1)
    }
    fun cap(c: V, wa: Float, wb: Float, dir: Float): List<V> {
        val r0 = (wa + wb) / 2
        return (1 until 6).map { k ->
            val ang = k / 6f * PI.toFloat()
            val r = wa + (wb - wa) * k / 6f
            c + n * (cos(ang) * r * dir) + u * (sin(ang) * r0 * 0.85f * dir)
        }
    }
    val pts = plus + cap(a + d * t1, w(t1, 1), w(t1, -1), 1f) + minus.reversed() + cap(a + d * t0, w(t0, -1), w(t0, 1), -1f)
    var wmax = 0f
    for (i in 0..10) {
        val t = t0 + (t1 - t0) * i / 10
        wmax = max(wmax, max(w(t, 1), w(t, -1)))
    }
    return Segment(pts, plus, minus, mix(a, b, (t0 + t1) / 2), n, wmax)
}

private class FigureArtist(
    private val scope: DrawScope,
    private val figure: Figure,
    private val pose: Pose,
    private val palette: FigurePalette,
) {
    private val scale = min(scope.size.width, scope.size.height) / 200f
    private val left = (scope.size.width - 200f * scale) / 2
    private val top = (scope.size.height - 200f * scale) / 2
    private val front = figure.frontView
    private val limbSign = if (front) 0 else -1
    private val torsoSign = if (front) 0 else 1

    private fun at(j: Joint) = V(pose.x(j), pose.y(j))
    private fun screen(v: V) = Offset(left + v.x * scale, top + v.y * scale)

    private val shoulder = at(Joint.Shoulder)
    private val hip = at(Joint.Hip)
    private val head = at(Joint.Head)
    private val up = (shoulder - hip).unit()
    private val lat = up.perp()

    // Outlines kept for the shadows one part casts onto another.
    private var torsoPts: List<List<V>> = emptyList()
    private var farArmPts: List<List<V>> = emptyList()
    private var farLegPts: List<List<V>> = emptyList()
    private var nearLegPts: List<List<V>> = emptyList()

    private fun tone(c: Color, far: Boolean) = if (far && !front) c.darker(0.16f) else c

    // ---------------------------------------------------------------- drawing helpers

    /** Smooth closed outline through the points (quadratic curves through the midpoints). */
    private fun smooth(pts: List<V>): Path = Path().apply {
        fun midpoint(a: V, b: V) = screen(V((a.x + b.x) / 2, (a.y + b.y) / 2))
        val start = midpoint(pts.last(), pts.first())
        moveTo(start.x, start.y)
        for (i in pts.indices) {
            val c = screen(pts[i])
            val m = midpoint(pts[i], pts[(i + 1) % pts.size])
            quadraticTo(c.x, c.y, m.x, m.y)
        }
        close()
    }

    private fun union(paths: List<Path>): Path = paths.reduce { acc, p -> Path.combine(PathOperation.Union, acc, p) }

    /** Rounded "3D" shading: rim, highlight, base colour, core shadow, reflected light. */
    private fun shading(base: Color, from: V, to: V) = Brush.linearGradient(
        0f to base.lighter(0.12f),
        0.2f to base.lighter(0.3f),
        0.5f to base,
        0.8f to base.darker(0.36f),
        1f to base.darker(0.2f),
        start = screen(from),
        end = screen(to),
    )

    private fun fillAndEdge(path: Path, brush: Brush, base: Color) = with(scope) {
        drawPath(path, brush)
        drawPath(path, base.darker(0.5f), style = Stroke(width = 0.9f * scale, join = StrokeJoin.Round))
    }

    private fun shape(s: Segment, base: Color, gloss: Float = 0.3f) {
        val lit = (s.n dot LIGHT) > 0
        val side = if (lit) s.n else s.n * -1f
        fillAndEdge(smooth(s.pts), shading(base, s.mid + side * s.wmax, s.mid - side * s.wmax), base)
        if (gloss > 0f) {
            // A soft shine along the lit side, like light on a rounded muscle.
            val rail = if (lit) s.plus else s.minus
            val line = (3..10).map { i -> mix(mix(s.plus[i], s.minus[i], 0.5f), rail[i], 0.55f) }
            stroke(line, Color.White.copy(alpha = gloss), 1.5f)
        }
    }

    private fun blob(pts: List<V>, base: Color, c: V, r: Float) =
        fillAndEdge(smooth(pts), shading(base, c + LIGHT * r, c - LIGHT * r), base)

    private fun stroke(points: List<V>, color: Color, width: Float, cap: StrokeCap = StrokeCap.Round) {
        val path = Path().apply {
            val first = screen(points.first())
            moveTo(first.x, first.y)
            points.drop(1).forEach { screen(it).let { p -> lineTo(p.x, p.y) } }
        }
        scope.drawPath(path, color, style = Stroke(width = width * scale, cap = cap, join = StrokeJoin.Round))
    }

    private fun curve(a: V, control: V, b: V, color: Color, width: Float) {
        val path = Path().apply {
            val s = screen(a)
            val c = screen(control)
            val e = screen(b)
            moveTo(s.x, s.y)
            quadraticTo(c.x, c.y, e.x, e.y)
        }
        scope.drawPath(path, color, style = Stroke(width = width * scale, cap = StrokeCap.Round))
    }

    /** The shadow one part casts onto another: only where it lands on the body, never on the background. */
    private fun cast(onto: List<List<V>>, from: List<List<V>>) {
        if (onto.isEmpty() || from.isEmpty()) return
        val clip = union(onto.map { smooth(it) })
        val shadow = union(from.map { smooth(it) })
        with(scope) {
            clipPath(clip) {
                translate(SHADOW_SHIFT.x * scale, SHADOW_SHIFT.y * scale) {
                    drawPath(shadow, Look.shadow, alpha = 0.2f)
                }
            }
        }
    }

    private fun oval(c: V, rx: Float, ry: Float, u: V, n: V, count: Int, stretchBelow: Float = 0f): List<V> =
        (0 until count).map { k ->
            val ang = k.toFloat() / count * 2 * PI.toFloat()
            val sy = sin(ang)
            val squeeze = if (sy < 0) 1 + stretchBelow * sy else 1f
            c + u * (cos(ang) * rx * squeeze) + n * (sy * ry)
        }

    // ---------------------------------------------------------------- body parts

    private fun armRoot(elbow: V) =
        if (front) shoulder + lat * (sign((elbow - shoulder) dot lat) * 12.2f) + up * -4.5f else shoulder

    private fun legRoot(knee: V) = if (front) hip + lat * (sign((knee - hip) dot lat) * 6.6f) else hip

    private fun shoe(knee: V, ankle: V, toe: V, far: Boolean) {
        val fwd = toe - ankle
        val l = max(fwd.length, 6f)
        val u = fwd.unit()
        var v = V(u.y, -u.x)
        if ((v dot (knee - ankle)) < 0) v = v * -1f
        fun w(x: Float, y: Float) = ankle + u * x + v * y
        val upper = listOf(
            w(-6.6f, -1.2f), w(-7.1f, 2.4f), w(-5.6f, 6.6f), w(-1.2f, 7.4f), w(2.6f, 5.4f),
            w(l * 0.6f, 3.6f), w(l + 1.4f, 1.3f), w(l + 2.6f, -0.9f), w(l + 1.2f, -1.6f), w(-6.2f, -1.6f),
        )
        val sole = listOf(w(-6.9f, -3.6f), w(l + 1.4f, -3.6f), w(l + 2.7f, -1.6f), w(l + 1.8f, -0.7f), w(-6.9f, -0.7f))
        val base = tone(Look.shoe, far)
        blob(upper, base, w(l / 2 - 2, 2f), 7f)
        val solePath = smooth(sole)
        scope.drawPath(solePath, tone(Look.sole, far))
        scope.drawPath(solePath, Look.sole.darker(0.45f), style = Stroke(width = 0.8f * scale))
        stroke(listOf(w(-6.6f, -3.6f), w(l + 1.3f, -3.6f)), Color(0xFF3A3F45), 1.1f)
        curve(w(-4.5f, 1.6f), w(l * 0.25f, 4.6f), w(l * 0.62f, 1.4f), tone(Look.accent, far), 1.5f)
        stroke(listOf(w(1.2f, 5.3f), w(3.4f, 4.4f)), base.lighter(0.6f), 0.8f)
        stroke(listOf(w(3.6f, 4.6f), w(5.8f, 3.8f)), base.lighter(0.6f), 0.8f)
    }

    private fun leg(kneeJoint: Joint, ankleJoint: Joint, toeJoint: Joint, far: Boolean) {
        val knee = at(kneeJoint)
        val ankle = at(ankleJoint)
        val root = legRoot(knee)
        val pants = tone(Look.pants, far)
        val shin = segment(knee, ankle, Profiles.shinInPants, limbSign)
        val thigh = segment(root, knee, if (front) Profiles.thighFront else Profiles.thigh, limbSign)
        if (far) farLegPts = listOf(shin.pts, thigh.pts) else if (!front) cast(farLegPts, listOf(shin.pts, thigh.pts))
        shape(shin, pants, 0.12f)
        // Gathered cuff at the ankle.
        stroke(listOf(mix(knee, ankle, 0.86f), mix(knee, ankle, 0.97f)), pants.darker(0.35f).copy(alpha = 0.55f), 7.6f, StrokeCap.Butt)
        shape(thigh, pants, 0.12f)
        if (!front) {
            // Side stripe of the track pants.
            stroke(listOf(mix(root, knee, 0.05f), knee, mix(knee, ankle, 0.85f)), pants.lighter(0.35f).copy(alpha = 0.7f), 0.9f)
        }
        if (!far) nearLegPts = listOf(shin.pts, thigh.pts)
        shoe(knee, ankle, at(toeJoint), far)
    }

    private fun hand(elbow: V, wrist: V, far: Boolean) {
        val u = (wrist - elbow).unit()
        val c = wrist + u * 3.2f
        blob(oval(c, 4.4f, 3.5f, u, u.perp(), 12), tone(Look.skin, far), c, 4f)
    }

    private fun arm(elbowJoint: Joint, wristJoint: Joint, far: Boolean) {
        val elbow = at(elbowJoint)
        val wrist = at(wristJoint)
        val root = armRoot(elbow)
        val skin = tone(Look.skin, far)
        val shirt = tone(Look.shirt, far)
        val upperProfile = if (front) Profiles.upperArmFront else Profiles.upperArm
        val fore = segment(elbow, wrist, Profiles.forearm, limbSign)
        val upper = segment(root, elbow, upperProfile, limbSign)
        val sleeve = segment(
            root, elbow,
            if (front) slice(upperProfile, 0f, 0.42f, 0.6f) else slice(Profiles.upperArm, -0.14f, 0.46f, 1.3f),
            limbSign,
        )
        if (far) farArmPts = listOf(fore.pts, upper.pts, sleeve.pts)
        else if (!front) cast(torsoPts + nearLegPts, listOf(fore.pts, upper.pts, sleeve.pts))
        shape(fore, skin)
        hand(elbow, wrist, far)
        shape(upper, skin)
        shape(sleeve, shirt, 0.22f)
        stroke(listOf(sleeve.plus.last(), sleeve.minus.last()), shirt.darker(0.4f).copy(alpha = 0.6f), 0.9f, StrokeCap.Butt)
    }

    private fun torso() {
        val profile = if (front) Profiles.torsoFront else Profiles.torso
        val pelvis = segment(hip, shoulder, slice(profile, if (front) -0.03f else -0.12f, 0.3f), torsoSign)
        val shirt = segment(hip, shoulder, slice(profile, 0.2f, 1.08f, 0.4f), torsoSign)
        torsoPts = listOf(pelvis.pts, shirt.pts)
        if (!front) cast(farArmPts, torsoPts)
        shape(pelvis, Look.pants, 0.12f)
        shape(shirt, Look.shirt, 0.22f)
        val waist = mix(hip, shoulder, 0.2f)
        if (!front) {
            // Fabric folds at the waist and under the chest.
            fun p(t: Float, k: Float) = mix(hip, shoulder, t) + lat * k
            val fold = Look.shirt.darker(0.4f).copy(alpha = 0.45f)
            curve(p(0.24f, 6f), p(0.3f, 2f), p(0.36f, -3f), fold, 0.8f)
            curve(p(0.27f, -6f), p(0.33f, -3f), p(0.42f, -6.5f), fold, 0.8f)
        }
        // Hem of the T-shirt.
        val frontWidth = widthAt(profile, 0.2f, true) + 0.4f
        val backWidth = widthAt(profile, 0.2f, false) + 0.4f
        stroke(listOf(waist + lat * frontWidth, waist - lat * backWidth), Look.shirt.darker(0.35f).copy(alpha = 0.6f), 1f, StrokeCap.Butt)
    }

    private fun headAndNeck() {
        val u = (head - shoulder).unit()
        val fw = u.perp()
        fun w(x: Float, y: Float) = head + fw * (x * HEAD_SIZE) + u * (y * HEAD_SIZE)
        val neck = segment(
            if (front) mix(shoulder, head, 0.12f) else shoulder,
            mix(shoulder, head, if (front) 0.5f else 0.62f),
            Profiles.neck, 0,
        )
        shape(neck, Look.skin, 0f)
        // The jaw shades the top of the neck.
        cast(listOf(neck.pts), listOf(listOf(w(-9f, -5f), w(-4.2f, -8.8f), w(1.8f, -10.4f), w(6.8f, -10.1f), w(10.3f, -7.6f), w(9f, 0f), w(-9f, 0f))))

        val sheen = Color.White.copy(alpha = 0.18f)
        if (!front) {
            val face = listOf(
                w(-11f, 1.5f), w(-10.4f, 7.8f), w(-6.4f, 12.4f), w(0f, 13.6f), w(6f, 12.3f), w(9.4f, 8.2f), w(10.4f, 3.4f),
                w(12.9f, -0.6f), w(11f, -2.6f), w(11.2f, -4.6f), w(10.3f, -7.6f), w(6.8f, -10.1f), w(1.8f, -10.4f),
                w(-4.2f, -8.8f), w(-9f, -5f), w(-11f, -1.4f),
            )
            val hair = listOf(
                w(-11.8f, -3.5f), w(-12.1f, 3f), w(-10.6f, 9.2f), w(-6.6f, 13.7f), w(0f, 14.9f), w(6.6f, 13.5f), w(10.3f, 9.6f),
                w(9.1f, 7.6f), w(4.2f, 8.3f), w(0.6f, 6.6f), w(-1.6f, 2.2f), w(-3.2f, -1.8f), w(-6.2f, -3.4f), w(-9.6f, -6.4f),
            )
            val earCentre = w(-1.6f, -0.6f)
            val ear = oval(earCentre, 2.4f * HEAD_SIZE, 3.5f * HEAD_SIZE, fw, u, 10)
            blob(face, Look.skin, head, 13f)
            blob(ear, Look.skin.darker(0.06f), earCentre, 3f)
            blob(hair, Look.hair, head, 14f)
            curve(w(-8.5f, 8f), w(-3f, 14f), w(4.5f, 12.2f), sheen, 1.6f)
            scope.drawCircle(Look.eye, radius = 1.05f * scale, center = screen(w(7.6f, 1.4f)))
            stroke(listOf(w(5.8f, 3.7f), w(9.5f, 3.4f)), Look.hair, 1.2f)
            stroke(listOf(w(8.6f, -5.4f), w(10.6f, -5.1f)), Look.skin.darker(0.35f), 0.8f)
        } else {
            val face = (0 until 24).map { k ->
                val ang = k / 24f * 2 * PI.toFloat()
                val sy = sin(ang)
                w(cos(ang) * 10.2f * (if (sy < 0) 1 + 0.2f * sy else 1f), sy * 12.8f)
            }
            val hair = (0..10).map { k ->
                val ang = (8f + k * 16.4f) * PI.toFloat() / 180f
                w(cos(ang) * 11.4f, sin(ang) * 14f)
            } + listOf(w(-8.6f, 5.2f), w(-4f, 8.4f), w(0f, 9f), w(4f, 8.4f), w(8.6f, 5.2f))
            for (sx in listOf(-1f, 1f)) {
                val c = w(sx * 10.2f, -0.4f)
                blob(oval(c, 2f * HEAD_SIZE, 3.3f * HEAD_SIZE, fw, u, 10), Look.skin.darker(0.06f), c, 3f)
            }
            blob(face, Look.skin, head, 13f)
            blob(hair, Look.hair, head, 14f)
            curve(w(-6.5f, 11.4f), w(-1f, 14.2f), w(4f, 12.6f), sheen, 1.6f)
            for (sx in listOf(-1f, 1f)) {
                scope.drawCircle(Look.eye, radius = 1f * scale, center = screen(w(sx * 3.9f, 1.3f)))
                stroke(listOf(w(sx * 2.2f, 3.6f), w(sx * 5.8f, 3.8f)), Look.hair, 1.1f)
            }
            stroke(listOf(w(0.3f, 0.2f), w(0.9f, -3f)), Look.skin.darker(0.25f), 0.9f)
            curve(w(-2.4f, -6.1f), w(0f, -7f), w(2.4f, -6.1f), Look.skin.darker(0.4f), 0.9f)
        }
    }

    // ---------------------------------------------------------------- scene and equipment

    private fun floorAndFurniture() = with(scope) {
        drawLine(palette.floor, screen(V(30f, 186f)), screen(V(176f, 186f)), strokeWidth = 5f * scale, cap = StrokeCap.Round)
        val feet = listOf(Joint.Ankle, Joint.Toe, Joint.FarAnkle, Joint.FarToe).map { pose.x(it) }
        val minX = feet.min()
        val maxX = feet.max()
        val rx = (maxX - minX) / 2 + 20f
        drawOval(
            color = Look.floorShadow.copy(alpha = 0.16f),
            topLeft = screen(V((minX + maxX) / 2 - rx, 186f - 3.6f)),
            size = Size(rx * 2 * scale, 7.2f * scale),
        )
        fun rect(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color) = drawRoundRect(
            color = color,
            topLeft = screen(V(x, y)),
            size = Size(w * scale, h * scale),
            cornerRadius = CornerRadius(r * scale),
        )
        figure.props.filterIsInstance<Prop.Block>().forEach { rect(it.x, it.y, it.w, it.h, it.r, palette.furniture) }
        figure.props.filterIsInstance<Prop.Disc>().forEach { disc ->
            drawCircle(palette.furniture, radius = disc.r * scale, center = screen(V(disc.x, disc.y)))
            drawCircle(palette.floor, radius = disc.r * 0.35f * scale, center = screen(V(disc.x, disc.y)))
        }
        if (Prop.Bench in figure.props) {
            val leg = Color(0xFF7D868F)
            val foot = Color(0xFF5E666F)
            rect(58f, 146f, 7f, 38f, 2f, leg)
            rect(113f, 146f, 7f, 38f, 2f, leg)
            rect(54f, 181f, 15f, 4f, 2f, foot)
            rect(109f, 181f, 15f, 4f, 2f, foot)
            rect(50f, 138f, 78f, 11f, 5f, Color(0xFF2E3338))
            rect(53f, 139.5f, 72f, 2.2f, 1.1f, Color(0xFF4A5158))
        }
    }

    private fun arrow() {
        val arrow = figure.arrow ?: return
        val down = if (arrow.toY > arrow.fromY) 1f else -1f
        fun head(y: Float, dir: Float) =
            stroke(listOf(V(arrow.x - 6, y - 6 * dir), V(arrow.x, y), V(arrow.x + 6, y - 6 * dir)), palette.arrow, 3f)
        stroke(listOf(V(arrow.x, arrow.fromY), V(arrow.x, arrow.toY)), palette.arrow, 3f)
        head(arrow.toY, down)
        if (arrow.bothWays) head(arrow.fromY, -down)
    }

    private fun handEquipment() = with(scope) {
        figure.props.filterIsInstance<Prop.Band>().forEach { band ->
            val end = band.toJoint?.let { at(it) } ?: V(band.x, band.y)
            stroke(listOf(at(band.joint), end), Look.band, 3.2f)
        }
        if (Prop.Rope in figure.props) {
            val a = at(Joint.Wrist)
            val b = at(Joint.FarWrist)
            // The curve's lowest point sits just under the feet.
            val lowest = max(pose.y(Joint.Toe), pose.y(Joint.FarToe)) + 3f
            curve(a, V((a.x + b.x) / 2 - 40f, 2 * lowest - (a.y + b.y) / 2), b, Look.rope, 2.4f)
        }
        val steel = listOf(Color(0xFFD5DAE0), Color(0xFF9AA2AB), Color(0xFF5D646C))
        val iron = listOf(Color(0xFF4A5057), Color(0xFF2E3338), Color(0xFF1E2226))
        val edge = Color(0xFF15181B)
        figure.props.filterIsInstance<Prop.Dumbbell>().forEach { db ->
            val c = screen(V(pose.x(db.joint) + db.dx, pose.y(db.joint) + db.dy))
            translate(c.x, c.y) {
                rotate(db.angle, pivot = Offset.Zero) {
                    fun box(x: Float, y: Float, w: Float, h: Float, r: Float, brush: Brush) = drawRoundRect(
                        brush = brush,
                        topLeft = Offset(x * scale, y * scale),
                        size = Size(w * scale, h * scale),
                        cornerRadius = CornerRadius(r * scale),
                    )
                    fun outline(x: Float, y: Float, w: Float, h: Float, r: Float) = drawRoundRect(
                        color = edge,
                        topLeft = Offset(x * scale, y * scale),
                        size = Size(w * scale, h * scale),
                        cornerRadius = CornerRadius(r * scale),
                        style = Stroke(width = 0.8f * scale),
                    )
                    box(-12f, -2.2f, 24f, 4.4f, 2.2f, Brush.verticalGradient(steel, startY = -2.2f * scale, endY = 2.2f * scale))
                    for (x in listOf(-19.5f, 11f)) {
                        box(x, -11f, 8.5f, 22f, 2.6f, Brush.horizontalGradient(iron, startX = x * scale, endX = (x + 8.5f) * scale))
                        outline(x, -11f, 8.5f, 22f, 2.6f)
                    }
                    for (x in listOf(-11.6f, 9f)) box(x, -7.5f, 2.6f, 15f, 1f, Brush.linearGradient(listOf(Color(0xFF454B52), Color(0xFF454B52))))
                }
            }
        }
        figure.props.filterIsInstance<Prop.Barbell>().forEach { bar ->
            val c = screen(V(pose.x(bar.joint) + bar.dx, pose.y(bar.joint) + bar.dy))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF4C535A), Color(0xFF202428)),
                    center = Offset(c.x - 2.6f * scale, c.y - 3.9f * scale),
                    radius = 18.2f * scale,
                ),
                radius = 13f * scale,
                center = c,
            )
            drawCircle(edge, radius = 13f * scale, center = c, style = Stroke(width = 0.8f * scale))
            drawCircle(Color(0xFF596068), radius = 9.6f * scale, center = c, style = Stroke(width = 1f * scale))
            drawCircle(Brush.verticalGradient(steel, startY = c.y - 3.4f * scale, endY = c.y + 3.4f * scale), radius = 3.4f * scale, center = c)
        }
    }

    fun draw() {
        floorAndFurniture()
        arrow()
        // Front view: both legs sit behind the hips. Side view: far limbs, body, then the near leg.
        leg(Joint.FarKnee, Joint.FarAnkle, Joint.FarToe, far = true)
        if (front) leg(Joint.Knee, Joint.Ankle, Joint.Toe, far = false)
        arm(Joint.FarElbow, Joint.FarWrist, far = true)
        torso()
        if (!front) leg(Joint.Knee, Joint.Ankle, Joint.Toe, far = false)
        headAndNeck()
        handEquipment()
        arm(Joint.Elbow, Joint.Wrist, far = false)
    }
}
