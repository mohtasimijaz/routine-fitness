package io.github.mohtasimijaz.routinefitness.ui.player

import io.github.mohtasimijaz.routinefitness.data.library.ExerciseLibrary
import io.github.mohtasimijaz.routinefitness.data.library.Venue
import io.github.mohtasimijaz.routinefitness.data.log.SetLog
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutLogDao
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutSession
import io.github.mohtasimijaz.routinefitness.domain.plan.DayType
import io.github.mohtasimijaz.routinefitness.domain.plan.PlannedExercise
import io.github.mohtasimijaz.routinefitness.domain.plan.Workout
import io.github.mohtasimijaz.routinefitness.domain.player.PlayerPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The real ActiveWorkout with an in-memory database: pause, leave, come back, do it again. */
class PauseAndRedoTest {

    /** Keeps sessions and sets in lists, like the real database does in tables. */
    private class FakeDao : WorkoutLogDao {
        val sessions = mutableListOf<WorkoutSession>()
        val sets = mutableListOf<SetLog>()
        private var nextId = 1L

        override suspend fun insertSession(session: WorkoutSession): Long =
            nextId++.also { sessions += session.copy(id = it) }
        override suspend fun finishSession(sessionId: Long, finishedAt: Long) = update(sessionId) { it.copy(finishedAtMillis = finishedAt) }
        override suspend fun deleteSession(sessionId: Long) {
            sessions.removeAll { it.id == sessionId }
            sets.removeAll { it.sessionId == sessionId }
        }
        override suspend fun setPaused(sessionId: Long, pausedAt: Long?) = update(sessionId) { it.copy(pausedAtMillis = pausedAt) }
        override suspend fun shiftStart(sessionId: Long, ms: Long) = update(sessionId) { it.copy(startedAtMillis = it.startedAtMillis + ms) }
        override suspend fun session(sessionId: Long) = sessions.firstOrNull { it.id == sessionId }
        override suspend fun latestSessionForDay(epochDay: Long) =
            sessions.filter { it.epochDay == epochDay }.maxByOrNull { it.startedAtMillis }
        override fun observeSessions(): Flow<List<WorkoutSession>> = MutableStateFlow(sessions.toList())
        override suspend fun deleteAll() {
            sessions.clear()
            sets.clear()
        }
        override suspend fun insertSet(set: SetLog): Long = nextId++.also { sets += set.copy(id = it) }
        override suspend fun setsForSession(sessionId: Long) = sets.filter { it.sessionId == sessionId }.sortedWith(compareBy({ it.itemIndex }, { it.setNumber }))
        override suspend fun setCount(sessionId: Long) = sets.count { it.sessionId == sessionId }
        override fun observeSetsForSession(sessionId: Long): Flow<List<SetLog>> = MutableStateFlow(sets.filter { it.sessionId == sessionId })
        override suspend fun lastWeightKg(exerciseId: String): Double? = null

        private fun update(id: Long, change: (WorkoutSession) -> WorkoutSession) {
            val i = sessions.indexOfFirst { it.id == id }
            if (i >= 0) sessions[i] = change(sessions[i])
        }
    }

    private fun planned(id: String, sets: Int, target: Int, rest: Int = 0) =
        PlannedExercise(checkNotNull(ExerciseLibrary.byId(id)) { id }, sets, target, rest)

    private val workout = Workout(
        dayType = DayType.FullBodyA,
        venue = Venue.Home,
        warmUp = listOf(planned("jumping_jacks", 1, 60)),
        main = listOf(planned("goblet_squat", 3, 10, rest = 90), planned("plank", 2, 30, rest = 60)),
        finisher = null,
        stretches = listOf(planned("hamstring_stretch", 1, 30)),
    )
    private val day = LocalDate.of(2026, 11, 18)

    /** Everything runs straight away (no waiting), so the test can check the result right after each step. */
    private fun open(dao: FakeDao) = ActiveWorkout(day, workout, dao, CoroutineScope(Dispatchers.Unconfined))

    @Test
    fun `pausing keeps the place and the timer, and the time away is not counted`() {
        val dao = FakeDao()
        val a = open(dao)
        a.skipItem() // warm-up skipped: on the squats
        a.completeSet() // 1 of 3 squat sets
        a.skipRest()
        val started = a.startedAtMs
        val pausedAt = System.currentTimeMillis()
        a.pause(now = pausedAt)
        assertNotNull(a.pausedAtMs)
        // Saved as unfinished and paused, so Today shows "Continue workout".
        val saved = dao.sessions.single()
        assertNull(saved.finishedAtMillis)
        assertEquals(pausedAt, saved.pausedAtMillis)
        // Back 10 minutes later: same exercise and set; 10 minutes moved off the training time.
        a.resumeIfPaused(now = pausedAt + 600_000)
        assertNull(a.pausedAtMs)
        assertEquals(1, a.state?.itemIndex)
        assertEquals(2, a.state?.setNumber)
        assertEquals(started + 600_000, a.startedAtMs)
        assertEquals(started + 600_000, dao.sessions.single().startedAtMillis)
        assertNull(dao.sessions.single().pausedAtMillis)
    }

    @Test
    fun `a running countdown is frozen while paused`() {
        val dao = FakeDao()
        val a = open(dao)
        a.startTimer() // warm-up countdown, 60 s
        val t0 = System.currentTimeMillis()
        a.pause(now = t0)
        val phase = a.state?.phase as PlayerPhase.Timing
        assertTrue(phase.isPaused)
        val left = phase.pausedRemainingMs!!
        // Time passes while away; nothing runs out.
        a.tick(now = t0 + 3_600_000)
        assertEquals(left, (a.state?.phase as PlayerPhase.Timing).pausedRemainingMs)
        assertEquals(0, a.state?.itemIndex)
    }

    @Test
    fun `paused, then the app is closed, coming back continues and still skips the time away`() {
        val dao = FakeDao()
        val first = open(dao)
        first.completeSet() // warm-up done
        first.completeSet() // a squat set is saved
        val started = first.startedAtMs
        val pausedAt = System.currentTimeMillis() - 1_800_000 // paused 30 minutes ago
        first.pause(now = pausedAt)
        // The app was closed: a new ActiveWorkout reads the saved session.
        val again = open(dao)
        assertEquals(1, again.state?.itemIndex)
        assertEquals(2, again.state?.setNumber)
        val shifted = again.startedAtMs - started
        assertTrue("time away moved off: $shifted ms", shifted in 1_799_000..1_900_000)
        assertNull(dao.sessions.single().pausedAtMillis)
    }

    @Test
    fun `pausing before any set, then finishing, leaves nothing behind`() {
        val dao = FakeDao()
        val a = open(dao)
        a.pause()
        assertEquals(1, dao.sessions.size) // kept so Today can show "Continue workout"
        a.resumeIfPaused()
        a.finishNow()
        assertTrue("an empty workout is not kept", dao.sessions.isEmpty())
    }

    @Test
    fun `do it again, a finished exercise starts over, new sets are saved, nothing is lost`() {
        val dao = FakeDao()
        val a = open(dao)
        a.skipItem()
        repeat(3) { a.completeSet(); a.skipRest() } // all 3 squat sets: now on the plank
        assertEquals(2, a.state?.itemIndex)
        a.previousItem()
        assertEquals(1, a.state?.itemIndex)
        assertTrue(a.rules.isItemDone(a.state!!))
        val progressBefore = a.rules.doneSets(a.state!!)
        a.redoItem()
        val s = a.state!!
        assertEquals(1, s.setNumber)
        assertEquals(0, s.doneSets(1))
        // Progress doesn't drop while redoing.
        assertEquals(progressBefore, a.rules.doneSets(s))
        a.completeSet() // a 4th squat set saved (the redo)
        assertEquals(4, dao.sets.count { it.itemIndex == 1 })
        // Leaving the redo early: the squats still count as finished, and Next goes to the plank.
        a.skipItem()
        assertEquals(2, a.state?.itemIndex)
        assertEquals(3, a.state?.doneSets(1))
        assertEquals(progressBefore, a.rules.doneSets(a.state!!))
    }
}
