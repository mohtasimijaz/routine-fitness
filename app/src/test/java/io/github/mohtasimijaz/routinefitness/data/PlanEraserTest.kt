package io.github.mohtasimijaz.routinefitness.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanEraserTest {

    @Test
    fun `deleting the plan removes plan data and ends the plan last`() = runBlocking {
        val done = mutableListOf<String>()
        PlanEraser(
            deleteWorkouts = { done += "workouts" },
            deleteMealSwaps = { done += "swaps" },
            deleteDailyChecks = { done += "checks" },
            cancelReminder = { done += "reminder" },
            forgetActiveWorkout = { done += "active" },
            endPlan = { done += "endPlan" },
        ).deletePlan()
        assertEquals(setOf("workouts", "swaps", "checks", "reminder", "active", "endPlan"), done.toSet())
        assertEquals(6, done.size)
        // The "no plan" screens appear only when everything else is gone.
        assertEquals("endPlan", done.last())
        // No workout keeps running in the background.
        assertTrue(done.indexOf("active") < done.indexOf("workouts"))
        // Personal details and the weight log are never touched: there is no step for them.
        assertTrue("weights" !in done && "answers" !in done)
    }
}
