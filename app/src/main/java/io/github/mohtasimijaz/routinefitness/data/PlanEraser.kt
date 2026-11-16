package io.github.mohtasimijaz.routinefitness.data

/**
 * "Delete plan": removes everything that belongs to the user's plan, so the app
 * starts again from the welcome screen. Language and theme settings are kept.
 *
 * The answers (profile) are removed last: that is what switches the app back to
 * setup, so by then everything else is already gone.
 */
class PlanEraser(
    private val deleteWorkouts: suspend () -> Unit,
    private val deleteWeights: suspend () -> Unit,
    private val deleteMealSwaps: suspend () -> Unit,
    private val cancelReminder: () -> Unit,
    private val forgetActiveWorkout: () -> Unit,
    private val deleteAnswers: () -> Unit,
) {
    suspend fun eraseEverything() {
        forgetActiveWorkout()
        cancelReminder()
        deleteWorkouts()
        deleteWeights()
        deleteMealSwaps()
        deleteAnswers()
    }
}
