package io.github.mohtasimijaz.routinefitness.data

/**
 * "Delete plan": removes the plan and everything that belongs to it (finished
 * workouts, meal swaps, walk and meal ticks, the reminder, any workout in progress). The person's
 * details stay: name, body measurements, units, language, theme and weight log,
 * so a new plan can be made without typing them again.
 *
 * The plan is marked as ended last: that is what shows the "no plan" screens,
 * so by then everything else is already gone.
 */
class PlanEraser(
    private val deleteWorkouts: suspend () -> Unit,
    private val deleteMealSwaps: suspend () -> Unit,
    private val deleteDailyChecks: suspend () -> Unit,
    private val cancelReminder: () -> Unit,
    private val forgetActiveWorkout: () -> Unit,
    private val endPlan: () -> Unit,
) {
    suspend fun deletePlan() {
        forgetActiveWorkout()
        cancelReminder()
        deleteWorkouts()
        deleteMealSwaps()
        deleteDailyChecks()
        endPlan()
    }
}
