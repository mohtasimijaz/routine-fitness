package io.github.mohtasimijaz.routinefitness.domain.player

import io.github.mohtasimijaz.routinefitness.data.library.ExerciseLibrary
import io.github.mohtasimijaz.routinefitness.data.library.Venue
import io.github.mohtasimijaz.routinefitness.domain.plan.DayType
import io.github.mohtasimijaz.routinefitness.domain.plan.PlannedExercise
import io.github.mohtasimijaz.routinefitness.domain.plan.Workout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutPlayerTest {

    private fun planned(id: String, sets: Int, target: Int, rest: Int = 0) =
        PlannedExercise(checkNotNull(ExerciseLibrary.byId(id)) { id }, sets, target, rest)

    private val workout = Workout(
        dayType = DayType.FullBodyA,
        venue = Venue.Home,
        warmUp = listOf(planned("jumping_jacks", 1, 60)),
        main = listOf(
            planned("goblet_squat", 3, 10, rest = 90),
            planned("plank", 2, 30, rest = 60),
        ),
        finisher = planned("brisk_walk", 1, 10),
        stretches = listOf(planned("hamstring_stretch", 1, 30)),
    )
    private val items = playerItems(workout)
    private val rules = PlayerRules(items)
    private val start = rules.resume(emptyMap())

    @Test
    fun `items run warm-up, main, finisher, stretch in order`() {
        assertEquals(listOf(Part.WarmUp, Part.Main, Part.Main, Part.Finisher, Part.Stretch), items.map { it.part })
        assertEquals((0..4).toList(), items.map { it.index })
        assertTrue(items[1].usesWeight) // goblet squat: dumbbell
        assertFalse(items[2].usesWeight) // plank
        assertEquals(600, items[3].timerSeconds) // 10 minutes
        assertEquals(60, items[4].timerSeconds) // 30 s per side
        assertEquals(1 + 3 + 2 + 1 + 1, rules.totalSets)
    }

    @Test
    fun `warm-up moves straight on with no rest`() {
        var s = rules.startTimer(start, nowMs = 0)
        s = rules.tick(s, nowMs = 60_000)
        assertEquals(1, s.itemIndex)
        assertEquals(1, s.setNumber)
        assertEquals(PlayerPhase.Ready, s.phase)
    }

    @Test
    fun `sets with rest in between, then rest before the next exercise`() {
        var s = rules.resume(mapOf(0 to 1)) // warm-up done
        s = rules.completeSet(s, nowMs = 1_000)
        assertEquals(2, s.setNumber)
        val rest = s.phase as PlayerPhase.Resting
        assertEquals(91_000, rest.endsAtMs)

        s = rules.tick(s, nowMs = 50_000)
        assertTrue(s.phase is PlayerPhase.Resting)
        s = rules.tick(s, nowMs = 91_000)
        assertEquals(PlayerPhase.Ready, s.phase)

        s = rules.completeSet(s, nowMs = 100_000)
        s = rules.skipRest(s)
        s = rules.completeSet(s, nowMs = 200_000) // third and last set
        assertEquals(2, s.itemIndex)
        assertTrue("rest before the plank", s.phase is PlayerPhase.Resting)
        assertEquals(3, s.doneSets(1))
    }

    @Test
    fun `countdown can be paused and finishes the set by itself`() {
        var s = rules.resume(mapOf(0 to 1, 1 to 3)) // at the plank
        assertEquals(2, s.itemIndex)
        s = rules.startTimer(s, nowMs = 0)
        s = rules.pauseTimer(s, nowMs = 10_000)
        assertEquals(20_000, (s.phase as PlayerPhase.Timing).remainingMs(nowMs = 99_000))
        s = rules.tick(s, nowMs = 99_000) // paused: nothing happens
        assertEquals(0, s.doneSets(2))
        s = rules.resumeTimer(s, nowMs = 100_000)
        s = rules.tick(s, nowMs = 120_000)
        assertEquals(1, s.doneSets(2))
        assertEquals(2, s.setNumber)
        assertTrue(s.phase is PlayerPhase.Resting)
    }

    @Test
    fun `extra rest and skipping`() {
        var s = rules.resume(mapOf(0 to 1))
        s = rules.completeSet(s, nowMs = 0)
        s = rules.addRest(s, 15_000)
        assertEquals(105_000, (s.phase as PlayerPhase.Resting).endsAtMs)
        s = rules.skipRest(s)
        assertEquals(PlayerPhase.Ready, s.phase)
        s = rules.skipItem(s, nowMs = 0)
        assertEquals(2, s.itemIndex)
        assertEquals(PlayerPhase.Ready, s.phase)
    }

    @Test
    fun `per-side holds signal the switch halfway`() {
        var s = rules.resume(mapOf(0 to 1, 1 to 3, 2 to 2, 3 to 1)) // at the hamstring stretch
        assertEquals(4, s.itemIndex)
        s = rules.startTimer(s, nowMs = 0)
        assertFalse(rules.isSecondSide(s, nowMs = 20_000))
        assertTrue(rules.isSecondSide(s, nowMs = 31_000))
    }

    @Test
    fun `resuming after the app was closed and finishing`() {
        val s = rules.resume(mapOf(0 to 1, 1 to 2))
        assertEquals(1, s.itemIndex)
        assertEquals(3, s.setNumber)

        val nearlyDone = rules.resume(mapOf(0 to 1, 1 to 3, 2 to 2, 3 to 1))
        val done = rules.completeSet(nearlyDone, nowMs = 0)
        assertEquals(PlayerPhase.Finished, done.phase)
        assertEquals(rules.totalSets, rules.doneSets(done))
        assertEquals(PlayerPhase.Finished, rules.resume(mapOf(0 to 1, 1 to 3, 2 to 2, 3 to 1, 4 to 1)).phase)
    }

    @Test
    fun `previous goes back one exercise and keeps finished sets`() {
        // Warm-up done, then 1 of 3 squat sets, then the squats are skipped: now on the plank.
        var s = rules.resume(mapOf(0 to 1))
        s = rules.skipRest(rules.completeSet(s, nowMs = 0))
        s = rules.skipItem(s, nowMs = 0)
        assertEquals(2, s.itemIndex)
        // Back to the squats: the 2nd set is next, nothing was undone.
        s = rules.previousItem(s)
        assertEquals(1, s.itemIndex)
        assertEquals(2, s.setNumber)
        assertEquals(1, s.doneSets(1))
        assertEquals(PlayerPhase.Ready, s.phase)
        assertFalse(rules.isItemDone(s))
        // Back again to the finished warm-up: shown as done; Done and Start do nothing there.
        s = rules.previousItem(s)
        assertEquals(0, s.itemIndex)
        assertTrue(rules.isItemDone(s))
        assertEquals(s, rules.completeSet(s, nowMs = 0))
        assertEquals(s, rules.startTimer(s, nowMs = 0))
        assertEquals(1, s.doneSets(0))
        // Nothing before the first exercise.
        assertEquals(s, rules.previousItem(s))
        // "Next exercise" goes to the first one not finished: the squats with 2 sets left.
        assertEquals(1, rules.nextItem(s)?.index)
        s = rules.skipItem(s, nowMs = 0)
        assertEquals(1, s.itemIndex)
        assertEquals(2, s.setNumber)
    }

    @Test
    fun `previous drops a running countdown or rest without saving it`() {
        var s = rules.resume(mapOf(0 to 1, 1 to 3)) // on the plank
        s = rules.startTimer(s, nowMs = 0)
        assertTrue(s.phase is PlayerPhase.Timing)
        s = rules.previousItem(s)
        assertEquals(1, s.itemIndex)
        assertEquals(PlayerPhase.Ready, s.phase)
        assertEquals(0, s.doneSets(2))
        // Coming forward again starts the plank fresh.
        s = rules.skipItem(s, nowMs = 0)
        assertEquals(2, s.itemIndex)
        assertEquals(1, s.setNumber)
    }

    @Test
    fun `do it again only works on a finished exercise, and finishing keeps the earlier sets`() {
        var s = rules.resume(mapOf(0 to 1)) // on the squats, nothing done there
        assertEquals(s, rules.redoItem(s)) // not finished yet: nothing to redo
        s = rules.resume(mapOf(0 to 1, 1 to 3, 2 to 1)) // on the plank, 1 of 2 done
        s = rules.previousItem(s) // back to the finished squats
        s = rules.redoItem(s)
        assertEquals(0, s.doneSets(1))
        s = rules.completeSet(s, nowMs = 0) // 1 redo set
        // "Finish now" in the middle of the redo: the squats still count as 3 sets.
        val end = rules.finish(s)
        assertEquals(PlayerPhase.Finished, end.phase)
        assertEquals(3, end.doneSets(1))
        assertTrue(end.redoBackup.isEmpty())
        // Doing all 3 sets again ends the redo normally and moves on to the unfinished plank.
        var r = rules.redoItem(rules.previousItem(rules.resume(mapOf(0 to 1, 1 to 3, 2 to 1))))
        repeat(3) { r = rules.skipRest(rules.completeSet(r, nowMs = 0)) }
        assertEquals(2, r.itemIndex)
        assertEquals(2, r.setNumber)
        assertEquals(3, r.doneSets(1))
    }
}
