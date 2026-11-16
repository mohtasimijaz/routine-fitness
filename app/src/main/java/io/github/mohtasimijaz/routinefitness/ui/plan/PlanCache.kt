package io.github.mohtasimijaz.routinefitness.ui.plan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Keeps the most recently built plan in memory, so moving between screens
 * never rebuilds it. A new plan is built only when the answers change.
 */
object PlanCache {

    @Volatile
    private var last: Pair<UserProfile, FitnessPlan>? = null
    private val lock = Mutex()

    fun cached(profile: UserProfile): FitnessPlan? = last?.takeIf { it.first == profile }?.second

    /** Builds the plan in the background (only once per set of answers). */
    suspend fun get(profile: UserProfile): FitnessPlan = cached(profile) ?: lock.withLock {
        cached(profile) ?: withContext(Dispatchers.Default) { PlanGenerator.generate(profile) }
            .also { last = profile to it }
    }
}

/** The user's plan, or null for the moment it is being built. */
@Composable
fun rememberPlan(profile: UserProfile): FitnessPlan? {
    val plan by produceState(initialValue = PlanCache.cached(profile), profile) {
        value = PlanCache.get(profile)
    }
    return plan
}
