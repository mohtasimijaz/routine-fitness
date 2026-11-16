package io.github.mohtasimijaz.routinefitness.ui.picture

import io.github.mohtasimijaz.routinefitness.data.library.ExerciseLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class FiguresTest {

    @Test
    fun `every picture belongs to a real exercise`() {
        ExerciseFigures.ids.forEach { assertNotNull("Unknown exercise id: $it", ExerciseLibrary.byId(it)) }
    }

    @Test
    fun `every exercise has a picture`() {
        ExerciseLibrary.all.forEach { assertNotNull("No picture for ${it.id}", ExerciseFigures.forExercise(it.id)) }
        assertEquals(ExerciseLibrary.all.size, ExerciseFigures.ids.size)
    }

    @Test
    fun `figures stay on the grid and above the floor`() {
        ExerciseFigures.ids.forEach { id ->
            val figure = checkNotNull(ExerciseFigures.forExercise(id))
            listOf(figure.start, figure.end).forEach { pose ->
                Joint.entries.forEach { joint ->
                    assertTrue("$id $joint x", pose.x(joint) in 10f..190f)
                    assertTrue("$id $joint y", pose.y(joint) in 10f..186f)
                }
            }
        }
    }

    @Test
    fun `limbs keep roughly the same length while moving`() {
        // Upper and lower leg and the body should not stretch more than a third between start and end.
        val segments = listOf(Joint.Shoulder to Joint.Hip, Joint.Hip to Joint.Knee, Joint.Knee to Joint.Ankle)
        ExerciseFigures.ids.forEach { id ->
            val figure = checkNotNull(ExerciseFigures.forExercise(id))
            segments.forEach { (a, b) ->
                fun length(p: Pose) = hypot(p.x(a) - p.x(b), p.y(a) - p.y(b))
                val ratio = length(figure.end) / length(figure.start)
                assertTrue("$id $a–$b changes by ${ratio}", ratio in 0.75f..1.33f)
            }
        }
    }

    @Test
    fun `halfway between two poses is in the middle`() {
        val a = pose(*Array(13) { 0 to 0 })
        val b = pose(*Array(13) { 100 to 50 })
        val mid = a.towards(b, 0.5f)
        assertEquals(50f, mid.x(Joint.Head))
        assertEquals(25f, mid.y(Joint.FarWrist))
    }
}
