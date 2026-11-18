package io.github.mohtasimijaz.routinefitness.ui.player

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.mohtasimijaz.routinefitness.data.library.Measure
import io.github.mohtasimijaz.routinefitness.data.log.SetLog
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutLogDao
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutSession
import io.github.mohtasimijaz.routinefitness.domain.player.PlayerItem
import io.github.mohtasimijaz.routinefitness.domain.player.PlayerPhase
import io.github.mohtasimijaz.routinefitness.domain.player.PlayerRules
import io.github.mohtasimijaz.routinefitness.domain.player.PlayerState
import io.github.mohtasimijaz.routinefitness.domain.player.playerItems
import io.github.mohtasimijaz.routinefitness.domain.plan.Workout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * A workout in progress. Every finished set is saved straight away, so the
 * workout can be continued if the app is closed. Kept outside the screen
 * (see [ActiveWorkouts]) so turning the phone doesn't reset a rest timer.
 */
class ActiveWorkout internal constructor(
    val date: LocalDate,
    val workout: Workout,
    private val dao: WorkoutLogDao,
    private val scope: CoroutineScope,
    /** Unfinished workouts started before this time belong to an older plan and are not resumed. */
    val planCreatedAtMillis: Long = 0,
) {
    val rules = PlayerRules(playerItems(workout))
    val items: List<PlayerItem> get() = rules.items

    /** Null while the saved progress is being loaded. */
    var state: PlayerState? by mutableStateOf(null)
        private set
    var startedAtMs: Long by mutableLongStateOf(System.currentTimeMillis())
        private set
    var finishedAtMs: Long? by mutableStateOf(null)
        private set

    /** Set while the workout is paused: the user left the player and will come back later. */
    var pausedAtMs: Long? by mutableStateOf(null)
        private set

    /** Reps for the set about to be done, per item (starts at the target). */
    val repsDraft = mutableStateMapOf<Int, Int>()

    /** Weight in kg per item; null means not entered. Starts at the last weight used. */
    val weightKg = mutableStateMapOf<Int, Double?>()

    private var sessionId: Long? = null
    /** Saves happen one at a time, in order (so a fast second set can't create a second session). */
    private val saving = Mutex()
    private var secondSideCued = false

    /** Called by the screen to play a cue: rest over, countdown over, switch sides. */
    var onCue: (Cue) -> Unit = {}

    enum class Cue { RestOver, TimerDone, SwitchSides }

    init {
        scope.launch {
            val existing = dao.latestSessionForDay(date.toEpochDay())
            val session = existing?.takeIf { it.finishedAtMillis == null && it.startedAtMillis >= planCreatedAtMillis }
            val done = mutableMapOf<Int, Int>()
            if (session != null) {
                sessionId = session.id
                startedAtMs = session.startedAtMillis
                // Paused, then the app was closed: the time away still doesn't count.
                session.pausedAtMillis?.let { pausedAt ->
                    val away = (System.currentTimeMillis() - pausedAt).coerceAtLeast(0)
                    startedAtMs += away
                    saving.withLock {
                        dao.shiftStart(session.id, away)
                        dao.setPaused(session.id, null)
                    }
                }
                dao.setsForSession(session.id).forEach { done[it.itemIndex] = maxOf(done[it.itemIndex] ?: 0, it.setNumber) }
            }
            items.filter { it.usesWeight }.forEach { weightKg[it.index] = dao.lastWeightKg(it.exercise.id) }
            state = rules.resume(done)
        }
    }

    // ------------------------------------------------------------ Actions from the screen

    fun completeSet() = update { s, now ->
        if (rules.isItemDone(s)) return@update s
        val item = items[s.itemIndex]
        log(item, s.setNumber, amountDone(item, s, now), now)
        rules.completeSet(s, now).also { secondSideCued = false }
    }

    fun startTimer() = update { s, now -> rules.startTimer(s, now).also { secondSideCued = false } }
    fun pauseTimer() = update { s, now -> rules.pauseTimer(s, now) }
    fun resumeTimer() = update { s, now -> rules.resumeTimer(s, now) }
    fun addRest() = update { s, _ -> rules.addRest(s, EXTRA_REST_MS) }
    fun skipRest() = update { s, _ -> rules.skipRest(s) }
    fun skipItem() = update { s, now -> rules.skipItem(s, now) }
    fun previousItem() = update { s, _ -> rules.previousItem(s).also { secondSideCued = false } }
    fun redoItem() = update { s, _ -> rules.redoItem(s).also { secondSideCued = false } }

    /**
     * Pause: the user leaves the player and comes back later. A running countdown is frozen with its time
     * left; a rest between sets is over (they rested while away). The workout is saved as unfinished, so
     * Today shows "Continue workout", and the time away is not counted as training time.
     */
    fun pause(now: Long = System.currentTimeMillis()) {
        val s = state ?: return
        if (s.phase == PlayerPhase.Finished || pausedAtMs != null) return
        state = when (s.phase) {
            is PlayerPhase.Timing -> rules.pauseTimer(s, now)
            is PlayerPhase.Resting -> rules.skipRest(s)
            else -> s
        }
        pausedAtMs = now
        scope.launch {
            saving.withLock {
                val id = sessionId ?: dao.insertSession(
                    WorkoutSession(epochDay = date.toEpochDay(), dayType = workout.dayType.name, startedAtMillis = startedAtMs),
                ).also { sessionId = it }
                dao.setPaused(id, now)
            }
        }
    }

    /** Back in the player after a pause: carry on where it stopped; the time away doesn't count. */
    fun resumeIfPaused(now: Long = System.currentTimeMillis()) {
        val pausedAt = pausedAtMs ?: return
        val away = (now - pausedAt).coerceAtLeast(0)
        pausedAtMs = null
        startedAtMs += away
        scope.launch {
            saving.withLock {
                sessionId?.let {
                    dao.shiftStart(it, away)
                    dao.setPaused(it, null)
                }
            }
        }
    }

    /** Ends the session now and keeps what was done. */
    fun finishNow() = update { s, _ -> rules.finish(s) }

    fun setReps(itemIndex: Int, reps: Int) {
        repsDraft[itemIndex] = reps.coerceIn(1, 99)
    }

    fun setWeight(itemIndex: Int, kg: Double?) {
        weightKg[itemIndex] = kg?.coerceIn(0.0, 500.0)
    }

    /** Called every fraction of a second while the player is on screen. */
    fun tick(now: Long = System.currentTimeMillis()) {
        val s = state ?: return
        if (!secondSideCued && rules.isSecondSide(s, now)) {
            secondSideCued = true
            onCue(Cue.SwitchSides)
        }
        val wasResting = s.phase is PlayerPhase.Resting
        val timing = s.phase as? PlayerPhase.Timing
        if (timing != null && !timing.isPaused && timing.remainingMs(now) == 0L) {
            // Countdown over: save it like a finished set.
            onCue(Cue.TimerDone)
            completeSet()
            return
        }
        val next = rules.tick(s, now)
        if (next != s) {
            if (wasResting && next.phase == PlayerPhase.Ready) onCue(Cue.RestOver)
            state = next
        }
    }

    // ------------------------------------------------------------ Saving

    private inline fun update(change: (PlayerState, Long) -> PlayerState) {
        val s = state ?: return
        val now = System.currentTimeMillis()
        val next = change(s, now)
        state = next
        if (next.phase == PlayerPhase.Finished && finishedAtMs == null) {
            finishedAtMs = now
            scope.launch { saving.withLock { finishSession(now) } }
        }
    }

    private fun amountDone(item: PlayerItem, s: PlayerState, now: Long): Int = when (item.exercise.measure) {
        Measure.Reps -> repsDraft[item.index] ?: item.planned.target
        // A countdown stopped early saves the time actually done.
        Measure.Seconds, Measure.Minutes -> {
            val timing = s.phase as? PlayerPhase.Timing
            val doneMs = if (timing == null) item.timerSeconds * 1000L else item.timerSeconds * 1000L - timing.remainingMs(now)
            val perSide = if (item.exercise.perSide && item.exercise.measure == Measure.Seconds) 2 else 1
            val seconds = (doneMs / 1000.0 / perSide).roundToInt()
            if (item.exercise.measure == Measure.Minutes) (seconds / 60.0).roundToInt().coerceAtLeast(1) else seconds.coerceAtLeast(1)
        }
    }

    private fun log(item: PlayerItem, setNumber: Int, amount: Int, now: Long) {
        val weight = if (item.usesWeight) weightKg[item.index] else null
        scope.launch {
            saving.withLock { saveSet(item, setNumber, amount, weight, now) }
        }
    }

    private suspend fun saveSet(item: PlayerItem, setNumber: Int, amount: Int, weight: Double?, now: Long) {
        run {
            val id = sessionId ?: dao.insertSession(
                WorkoutSession(epochDay = date.toEpochDay(), dayType = workout.dayType.name, startedAtMillis = startedAtMs),
            ).also { sessionId = it }
            dao.insertSet(
                SetLog(
                    sessionId = id,
                    itemIndex = item.index,
                    exerciseId = item.exercise.id,
                    setNumber = setNumber,
                    amount = amount,
                    weightKg = weight,
                    completedAtMillis = now,
                ),
            )
        }
    }

    private suspend fun finishSession(now: Long) {
        val id = sessionId ?: return // nothing was done: nothing to save
        if (dao.setCount(id) == 0) dao.deleteSession(id) else dao.finishSession(id, now)
    }

    private companion object {
        const val EXTRA_REST_MS = 15_000L
    }
}

/** Keeps the one workout in progress alive while the screen is rebuilt (e.g. on rotation). */
object ActiveWorkouts {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var current: ActiveWorkout? = null

    fun get(date: LocalDate, workout: Workout, dao: WorkoutLogDao, planCreatedAtMillis: Long = 0): ActiveWorkout =
        // Same workout of the same plan (even if just finished, so turning the phone keeps the finish screen).
        current?.takeIf { it.date == date && it.workout == workout && it.planCreatedAtMillis == planCreatedAtMillis }
            ?: ActiveWorkout(date, workout, dao, scope, planCreatedAtMillis).also { current = it }

    /** Forget any workout in progress (used by "Delete plan"). */
    fun reset() {
        current = null
    }

    /** Forget the workout once the user has left the finish screen. */
    fun clear(active: ActiveWorkout) {
        if (current === active) current = null
    }
}

/** Short sound and buzz for the player's cues. */
class WorkoutCues(context: Context) {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    private val tones: ToneGenerator? = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80) }.getOrNull()

    fun play(cue: ActiveWorkout.Cue, sound: Boolean) {
        val pattern = when (cue) {
            ActiveWorkout.Cue.SwitchSides -> longArrayOf(0, 120)
            else -> longArrayOf(0, 180, 120, 180)
        }
        runCatching { vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1)) }
        if (sound) runCatching { tones?.startTone(ToneGenerator.TONE_PROP_BEEP2, 250) }
    }

    fun release() {
        tones?.release()
    }
}
