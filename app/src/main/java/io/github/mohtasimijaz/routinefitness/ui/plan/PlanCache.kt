package io.github.mohtasimijaz.routinefitness.ui.plan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import io.github.mohtasimijaz.routinefitness.data.plan.SavedMeals
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.domain.plan.FitnessPlan
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Keeps the most recently built plan in memory, so moving between screens
 * never rebuilds it. A new plan is built only when the answers change.
 * The chosen meals (the slow part) are also saved on the phone, so opening
 * the app again reuses them instead of choosing them all over.
 */
object PlanCache {

    @Volatile
    private var last: Pair<UserProfile, FitnessPlan>? = null
    private val lock = Mutex()

    fun cached(profile: UserProfile): FitnessPlan? = last?.takeIf { it.first == profile }?.second

    /** Builds the plan in the background (only once per set of answers). */
    suspend fun get(profile: UserProfile, saved: SavedMeals? = null): FitnessPlan = cached(profile) ?: lock.withLock {
        cached(profile) ?: withContext(Dispatchers.Default) {
            val key = PlanGenerator.mealsKey(profile)
            val savedDays = saved?.let { withContext(Dispatchers.IO) { it.load(key) } }
            val plan = PlanGenerator.generate(profile, savedDays)
            if (saved != null && savedDays?.size != plan.days.size) {
                withContext(Dispatchers.IO) { saved.save(key, plan.days.map { it.meals }) }
            }
            plan
        }.also { last = profile to it }
    }
}

/** The user's plan, or null for the moment it is being built. */
@Composable
fun rememberPlan(profile: UserProfile): FitnessPlan? {
    val context = LocalContext.current.applicationContext
    val plan by produceState(initialValue = PlanCache.cached(profile), profile) {
        value = PlanCache.get(profile, SavedMeals(File(context.filesDir, "plan_meals.txt")))
    }
    return plan
}
