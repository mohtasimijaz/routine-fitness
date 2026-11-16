package io.github.mohtasimijaz.routinefitness.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanEraserTest {

    @Test
    fun `deleting the plan removes everything, answers last`() = runBlocking {
        val done = mutableListOf<String>()
        val eraser = PlanEraser(
            deleteWorkouts = { done += "workouts" },
            deleteWeights = { done += "weights" },
            deleteMealSwaps = { done += "swaps" },
            cancelReminder = { done += "reminder" },
            forgetActiveWorkout = { done += "active" },
            deleteAnswers = { done += "answers" },
        )
        eraser.eraseEverything()
        assertEquals(setOf("workouts", "weights", "swaps", "reminder", "active", "answers"), done.toSet())
        assertEquals(6, done.size)
        // The app switches back to setup only when everything else is gone.
        assertEquals("answers", done.last())
        // No workout keeps running in the background.
        assertTrue(done.indexOf("active") < done.indexOf("workouts"))
    }
}
