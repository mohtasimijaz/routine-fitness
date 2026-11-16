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
)

/** All exercise pictures, by exercise id. */
object ExerciseFigures {

    private val figures: Map<String, Figure> = mapOf(
        // Approved samples (step 7a).
        "goblet_squat" to Figure(
            start = pose(100 to 38, 100 to 57, 98 to 110, 101 to 146, 99 to 181, 115 to 182, 97 to 146, 95 to 181, 111 to 182,
                108 to 82, 113 to 66, 104 to 82, 109 to 66),
            end = pose(101 to 75, 94 to 92, 76 to 140, 113 to 144, 101 to 181, 117 to 182, 109 to 144, 97 to 181, 113 to 182,
                110 to 116, 116 to 99, 106 to 116, 112 to 99),
            props = listOf(Prop.Dumbbell(Joint.Wrist, dx = 1f, dy = -2f, angle = 90f)),
            arrow = Arrow(48f, 92f, 140f, bothWays = true),
        ),
        "push_up" to Figure(
            start = pose(162 to 132, 142 to 138, 92 to 150, 66 to 163, 40 to 175, 37 to 183, 66 to 161, 40 to 173, 36 to 182,
                143 to 160, 144 to 182, 139 to 160, 140 to 182),
            end = pose(159 to 158, 140 to 161, 91 to 169, 65 to 173, 40 to 177, 37 to 183, 65 to 171, 40 to 175, 36 to 182,
                123 to 163, 144 to 182, 119 to 162, 140 to 182),
            arrow = Arrow(182f, 124f, 166f, bothWays = true),
        ),
        "one_arm_dumbbell_row" to Figure(
            start = pose(143 to 105, 124 to 108, 72 to 116, 80 to 149, 84 to 181, 99 to 182, 72 to 133, 46 to 133, 42 to 127,
                124 to 132, 124 to 156, 122 to 122, 124 to 135),
            end = pose(143 to 105, 124 to 108, 72 to 116, 80 to 149, 84 to 181, 99 to 182, 72 to 133, 46 to 133, 42 to 127,
                104 to 96, 110 to 118, 122 to 122, 124 to 135),
            props = listOf(Prop.Bench, Prop.Dumbbell(Joint.Wrist, dy = 3f)),
            arrow = Arrow(164f, 168f, 126f, bothWays = false),
        ),
        "plank" to Figure(
            start = pose(159 to 155, 140 to 158, 90 to 161, 65 to 168, 40 to 175, 37 to 183, 65 to 166, 40 to 173, 36 to 182,
                141 to 178, 164 to 179, 137 to 178, 160 to 179),
            end = pose(159 to 154, 140 to 157, 90 to 159, 65 to 167, 40 to 175, 37 to 183, 65 to 165, 40 to 173, 36 to 182,
                141 to 178, 164 to 179, 137 to 178, 160 to 179),
            hold = true,
        ),
    )

    fun forExercise(id: String): Figure? = figures[id]

    val ids: Set<String> get() = figures.keys
}
