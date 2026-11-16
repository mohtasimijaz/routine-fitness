package io.github.mohtasimijaz.routinefitness.ui.picture

/**
 * Exercise pictures as simple poses (the style approved in step 7a).
 *
 * Every picture is a side view of a person facing right on a 200 × 200 grid,
 * with the floor at y = 184. A [Figure] has a start and an end [Pose]; the
 * picture moves smoothly between them. All numbers are grid positions.
 */
enum class Joint {
    Head, Shoulder, Hip,
    Knee, Ankle, Toe, // near leg
    FarKnee, FarAnkle, FarToe, // far leg
    Elbow, Wrist, // near arm
    FarElbow, FarWrist, // far arm
}

/** Positions of all [Joint]s, as x, y pairs in [Joint] order. */
class Pose(private val xy: FloatArray) {
    init {
        require(xy.size == Joint.entries.size * 2) { "A pose needs ${Joint.entries.size} points" }
    }

    fun x(joint: Joint): Float = xy[joint.ordinal * 2]
    fun y(joint: Joint): Float = xy[joint.ordinal * 2 + 1]

    /** The pose a fraction [t] of the way from this one to [other]. */
    fun towards(other: Pose, t: Float): Pose =
        Pose(FloatArray(xy.size) { i -> xy[i] + (other.xy[i] - xy[i]) * t })

    override fun equals(other: Any?): Boolean = other is Pose && xy.contentEquals(other.xy)
    override fun hashCode(): Int = xy.contentHashCode()
}

/**
 * Builds a pose from 13 points in [Joint] order:
 * head, shoulder, hip, knee, ankle, toe, far knee, far ankle, far toe, elbow, wrist, far elbow, far wrist.
 */
fun pose(vararg points: Pair<Int, Int>): Pose {
    require(points.size == Joint.entries.size) { "Expected ${Joint.entries.size} points, got ${points.size}" }
    return Pose(FloatArray(points.size * 2) { i -> (if (i % 2 == 0) points[i / 2].first else points[i / 2].second).toFloat() })
}

/** Equipment and furniture drawn with the figure. */
sealed interface Prop {
    /** A dumbbell held at [joint], turned [angle] degrees (0 = lying flat, 90 = upright). */
    data class Dumbbell(val joint: Joint, val dx: Float = 0f, val dy: Float = 0f, val angle: Float = 0f) : Prop

    /** A flat bench under the figure (seat from x = 50 to 128, top at y = 139). */
    data object Bench : Prop

    /** A piece of furniture (box, step, chair part, table part, wall) drawn behind the figure. */
    data class Block(val x: Float, val y: Float, val w: Float, val h: Float, val r: Float = 3f) : Prop

    /** A round machine part, e.g. a bike wheel, drawn behind the figure. */
    data class Disc(val x: Float, val y: Float, val r: Float) : Prop

    /** A barbell seen from the side (its weight plate), held at [joint]. */
    data class Barbell(val joint: Joint, val dx: Float = 0f, val dy: Float = 0f) : Prop

    /** A resistance band or cable from [joint] to another joint, or to a fixed point. */
    data class Band(val joint: Joint, val toJoint: Joint? = null, val x: Float = 0f, val y: Float = 0f) : Prop

    /** A skipping rope from hand to hand, passing just under the feet. */
    data object Rope : Prop
}

/** The green arrow showing the direction of movement (vertical, at x). */
data class Arrow(val x: Float, val fromY: Float, val toY: Float, val bothWays: Boolean)

data class Figure(
    val start: Pose,
    val end: Pose,
    val props: List<Prop> = emptyList(),
    val arrow: Arrow? = null,
    /** A still hold (plank, wall sit): gentle "breathing" instead of a full movement. */
    val hold: Boolean = false,
    /** Seen from the front (jumping jacks, side lunge): both sides drawn in the main colour. */
    val frontView: Boolean = false,
)

/** All exercise pictures, by exercise id (the data is in FigureData.kt). */
object ExerciseFigures {

    fun forExercise(id: String): Figure? = generatedFigures[id]

    val ids: Set<String> get() = generatedFigures.keys
}
