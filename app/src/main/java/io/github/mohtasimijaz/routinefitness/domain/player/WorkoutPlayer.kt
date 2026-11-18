package io.github.mohtasimijaz.routinefitness.domain.player

import io.github.mohtasimijaz.routinefitness.data.library.Exercise
import io.github.mohtasimijaz.routinefitness.data.library.Gear
import io.github.mohtasimijaz.routinefitness.data.library.Measure
import io.github.mohtasimijaz.routinefitness.domain.plan.PlannedExercise
import io.github.mohtasimijaz.routinefitness.domain.plan.Workout

/** The parts of a session, in the order they are done. */
enum class Part { WarmUp, Main, Finisher, Stretch }

/** One exercise in the player, with everything needed to run it. */
data class PlayerItem(val index: Int, val part: Part, val planned: PlannedExercise) {
    val exercise: Exercise get() = planned.exercise
    val sets: Int get() = planned.sets

    /** Reps are counted by the user; seconds and minutes use a countdown. */
    val isTimed: Boolean get() = exercise.measure != Measure.Reps

    /** Countdown length. Per-side holds run twice as long, with a "switch sides" cue halfway. */
    val timerSeconds: Int
        get() = when (exercise.measure) {
            Measure.Reps -> 0
            Measure.Seconds -> planned.target * if (exercise.perSide) 2 else 1
            Measure.Minutes -> planned.target * 60
        }

    /** Rest after each set (only main exercises have rest). */
    val restSeconds: Int get() = if (part == Part.Main) planned.restSeconds else 0

    /** Exercises where the user can note the weight they lifted. */
    val usesWeight: Boolean get() = part == Part.Main && exercise.gear in WEIGHTED_GEAR

    private companion object {
        val WEIGHTED_GEAR = setOf(Gear.Dumbbells, Gear.Barbell, Gear.Machine, Gear.Cable)
    }
}

/** Warm-up, main exercises, finisher and stretches as one list. */
fun playerItems(workout: Workout): List<PlayerItem> {
    val parts = listOf(
        Part.WarmUp to workout.warmUp,
        Part.Main to workout.main,
        Part.Finisher to listOfNotNull(workout.finisher),
        Part.Stretch to workout.stretches,
    )
    var index = 0
    return parts.flatMap { (part, list) -> list.map { PlayerItem(index++, part, it) } }
}

/** What the player is doing right now. Times are in milliseconds since 1970 (System.currentTimeMillis). */
sealed interface PlayerPhase {
    /** Waiting for the user: "Set done" for reps, "Start" for a countdown. */
    data object Ready : PlayerPhase

    /** A countdown is running, or paused with [pausedRemainingMs] left. */
    data class Timing(val endsAtMs: Long, val pausedRemainingMs: Long? = null) : PlayerPhase {
        val isPaused: Boolean get() = pausedRemainingMs != null
        fun remainingMs(nowMs: Long): Long = pausedRemainingMs ?: (endsAtMs - nowMs).coerceAtLeast(0)
    }

    /** Resting between sets until [endsAtMs]. */
    data class Resting(val endsAtMs: Long, val totalMs: Long) : PlayerPhase {
        fun remainingMs(nowMs: Long): Long = (endsAtMs - nowMs).coerceAtLeast(0)
    }

    data object Finished : PlayerPhase
}

data class PlayerState(
    val itemIndex: Int,
    /** 1-based set of the current item. */
    val setNumber: Int,
    val phase: PlayerPhase,
    /** Sets finished per item index. */
    val done: Map<Int, Int>,
    /**
     * Exercises being done again ("Do it again"), with the sets they had before. If the redo is left
     * unfinished, the exercise keeps its earlier sets, so progress never goes backwards.
     */
    val redoBackup: Map<Int, Int> = emptyMap(),
) {
    fun doneSets(itemIndex: Int): Int = done[itemIndex] ?: 0

    /** Sets that count for progress: a redo in progress never counts less than before. */
    fun countedSets(itemIndex: Int): Int = maxOf(doneSets(itemIndex), redoBackup[itemIndex] ?: 0)
}

/**
 * The rules of the workout player as plain functions on [PlayerState],
 * so they can be checked without a phone.
 */
class PlayerRules(val items: List<PlayerItem>) {

    /** Where to start, given the sets already saved (resuming after the app was closed). */
    fun resume(done: Map<Int, Int>): PlayerState {
        val next = items.firstOrNull { (done[it.index] ?: 0) < it.sets }
            ?: return PlayerState(items.lastIndex.coerceAtLeast(0), 1, PlayerPhase.Finished, done)
        return PlayerState(next.index, (done[next.index] ?: 0) + 1, PlayerPhase.Ready, done)
    }

    /** The user finished the current set (or a countdown reached zero). */
    fun completeSet(state: PlayerState, nowMs: Long): PlayerState {
        if (state.phase == PlayerPhase.Finished || isItemDone(state)) return state
        val item = items[state.itemIndex]
        val done = state.done + (item.index to state.doneSets(item.index) + 1)
        val doneHere = done.getValue(item.index)
        val rest = item.restSeconds * 1000L
        return when {
            doneHere < item.sets -> state.copy(
                setNumber = doneHere + 1,
                phase = if (rest > 0) PlayerPhase.Resting(nowMs + rest, rest) else PlayerPhase.Ready,
                done = done,
            )
            else -> moveToNextItem(settleRedo(state.copy(done = done)), nowMs, restFirst = rest > 0)
        }
    }

    /** Skip the rest of the current exercise without saving anything more for it. */
    fun skipItem(state: PlayerState, nowMs: Long): PlayerState =
        if (state.phase == PlayerPhase.Finished) state else moveToNextItem(settleRedo(state), nowMs, restFirst = false)

    /**
     * "Do it again": start a finished exercise over from set 1. The new sets are saved as well;
     * if the redo is left early, the exercise still counts as finished.
     */
    fun redoItem(state: PlayerState): PlayerState {
        if (state.phase == PlayerPhase.Finished || !isItemDone(state)) return state
        val index = state.itemIndex
        return state.copy(
            setNumber = 1,
            phase = PlayerPhase.Ready,
            done = state.done + (index to 0),
            redoBackup = state.redoBackup + (index to state.countedSets(index)),
        )
    }

    /** Ends the session now, keeping everything done (an unfinished redo keeps the earlier sets). */
    fun finish(state: PlayerState): PlayerState = settleRedo(state).copy(phase = PlayerPhase.Finished)

    /**
     * Go back one exercise, to see it again or finish sets that were skipped. A running countdown or rest
     * is dropped (nothing more is saved for it); finished sets stay finished and are never counted twice.
     */
    fun previousItem(state: PlayerState): PlayerState {
        if (state.phase == PlayerPhase.Finished || state.itemIndex == 0) return state
        val previous = items[state.itemIndex - 1]
        val settled = settleRedo(state)
        return settled.copy(
            itemIndex = previous.index,
            setNumber = (settled.doneSets(previous.index) + 1).coerceAtMost(previous.sets),
            phase = PlayerPhase.Ready,
        )
    }

    /** True when every set of the exercise on screen is already done (e.g. after going back to it). */
    fun isItemDone(state: PlayerState): Boolean =
        items.getOrNull(state.itemIndex)?.let { state.doneSets(it.index) >= it.sets } == true

    fun startTimer(state: PlayerState, nowMs: Long): PlayerState {
        val item = items[state.itemIndex]
        if (!item.isTimed || state.phase != PlayerPhase.Ready || isItemDone(state)) return state
        return state.copy(phase = PlayerPhase.Timing(nowMs + item.timerSeconds * 1000L))
    }

    fun pauseTimer(state: PlayerState, nowMs: Long): PlayerState {
        val timing = state.phase as? PlayerPhase.Timing ?: return state
        if (timing.isPaused) return state
        return state.copy(phase = timing.copy(pausedRemainingMs = timing.remainingMs(nowMs)))
    }

    fun resumeTimer(state: PlayerState, nowMs: Long): PlayerState {
        val timing = state.phase as? PlayerPhase.Timing ?: return state
        val remaining = timing.pausedRemainingMs ?: return state
        return state.copy(phase = PlayerPhase.Timing(nowMs + remaining))
    }

    fun addRest(state: PlayerState, extraMs: Long): PlayerState {
        val resting = state.phase as? PlayerPhase.Resting ?: return state
        return state.copy(phase = PlayerPhase.Resting(resting.endsAtMs + extraMs, resting.totalMs + extraMs))
    }

    fun skipRest(state: PlayerState): PlayerState =
        if (state.phase is PlayerPhase.Resting) state.copy(phase = PlayerPhase.Ready) else state

    /** Called regularly by the screen: ends rests and countdowns whose time is up. */
    fun tick(state: PlayerState, nowMs: Long): PlayerState = when (val phase = state.phase) {
        is PlayerPhase.Resting -> if (phase.remainingMs(nowMs) == 0L) state.copy(phase = PlayerPhase.Ready) else state
        is PlayerPhase.Timing -> if (!phase.isPaused && phase.remainingMs(nowMs) == 0L) completeSet(state, nowMs) else state
        else -> state
    }

    /** True when the countdown has just passed the halfway point of a per-side hold. */
    fun isSecondSide(state: PlayerState, nowMs: Long): Boolean {
        val item = items.getOrNull(state.itemIndex) ?: return false
        val timing = state.phase as? PlayerPhase.Timing ?: return false
        return item.exercise.perSide && item.exercise.measure == Measure.Seconds &&
            timing.remainingMs(nowMs) <= item.timerSeconds * 500L
    }

    /** The exercise that comes after this one: the next one not finished yet (where Done or Skip goes). */
    fun nextItem(state: PlayerState): PlayerItem? =
        items.drop(state.itemIndex + 1).firstOrNull { state.doneSets(it.index) < it.sets }

    /** Total sets in the session and how many are done, for progress. */
    val totalSets: Int get() = items.sumOf { it.sets }
    fun doneSets(state: PlayerState): Int = items.sumOf { state.countedSets(it.index).coerceAtMost(it.sets) }

    /** Leaving an exercise that was being done again: it keeps at least the sets it had before. */
    private fun settleRedo(state: PlayerState): PlayerState {
        if (state.redoBackup.isEmpty()) return state
        val done = state.done.toMutableMap()
        state.redoBackup.forEach { (index, before) -> done[index] = maxOf(done[index] ?: 0, before) }
        return state.copy(done = done, redoBackup = emptyMap())
    }

    private fun moveToNextItem(state: PlayerState, nowMs: Long, restFirst: Boolean): PlayerState {
        val next = items.drop(state.itemIndex + 1).firstOrNull { state.doneSets(it.index) < it.sets }
            ?: return state.copy(phase = PlayerPhase.Finished)
        val item = items[state.itemIndex]
        // Rest between main exercises; no rest before warm-up, finisher or stretch items.
        val rest = if (restFirst && next.part == Part.Main) item.restSeconds * 1000L else 0L
        return state.copy(
            itemIndex = next.index,
            setNumber = state.doneSets(next.index) + 1,
            phase = if (rest > 0) PlayerPhase.Resting(nowMs + rest, rest) else PlayerPhase.Ready,
        )
    }
}
