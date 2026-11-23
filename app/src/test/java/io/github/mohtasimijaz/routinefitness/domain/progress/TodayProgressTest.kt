package io.github.mohtasimijaz.routinefitness.domain.progress

import io.github.mohtasimijaz.routinefitness.data.log.DailyCheck
import io.github.mohtasimijaz.routinefitness.data.log.DayChecks
import io.github.mohtasimijaz.routinefitness.data.log.SetLog
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutSession
import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.HeightUnit
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanGenerator
import io.github.mohtasimijaz.routinefitness.domain.player.playerItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class TodayProgressTest {

    // Mon/Wed/Fri, 4 weeks from Monday 16 Nov 2026.
    private val start = LocalDate.of(2026, 11, 16)
    private val plan = PlanGenerator.generate(
        UserProfile(
            name = "", sex = Sex.Male, ageYears = 30, heightCm = 175.0, weightKg = 78.4,
            heightUnit = HeightUnit.Cm, weightUnit = WeightUnit.Kg, goal = Goal.StayFit, level = Level.Beginner,
            place = TrainingPlace.Home, equipment = setOf(Equipment.Dumbbells),
            trainingDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            dietType = DietType.NonVeg, foodStyle = FoodStyle.Mixed, planWeeks = 4, reminderTime = null, startDate = start,
        ),
    )
    private val mon = plan.day(start)!!
    private val tue = plan.day(start.plusDays(1))!!
    private val workout = mon.workout!!
    private fun session(finished: Boolean) = WorkoutSession(
        id = 1, epochDay = mon.date.toEpochDay(), dayType = workout.dayType.key, startedAtMillis = 0,
        finishedAtMillis = if (finished) 60_000 else null,
    )
    private fun set(item: Int, number: Int) = SetLog(0, 1, item, "x", number, 10, null, 0)

    @Test
    fun `workout ring counts sets like the player and never more than planned`() {
        val total = playerItems(workout).sumOf { it.sets }
        val first = playerItems(workout).first()
        val sets = listOf(set(first.index, 1), set(first.index, 1), set(first.index, first.sets + 5))
        val rings = DayRings.of(mon, session(finished = false), sets, DayChecks.None, mealsTotal = 5)
        assertEquals(total, rings.setsTotal)
        assertEquals(first.sets, rings.setsDone)
        assertTrue(rings.workoutFraction in 0f..1f)
    }

    @Test
    fun `finished workout fills its ring, a rest day counts as done`() {
        val finishedEarly = DayRings.of(mon, session(finished = true), listOf(set(0, 1)), DayChecks.None, 5)
        assertEquals(1f, finishedEarly.workoutFraction)
        assertTrue(finishedEarly.workoutFinished)
        // The real count is kept (not shown as "all sets done").
        assertEquals(1, finishedEarly.setsDone)
        val rest = DayRings.of(tue, null, emptyList(), DayChecks.None, 5)
        assertTrue(rest.isRestDay)
        assertEquals(1f, rest.workoutFraction)
    }

    @Test
    fun `day is complete only with workout, walk and every meal`() {
        val walkAndAll = DayChecks(walkDone = true, mealsEaten = setOf(0, 1, 2, 3, 4))
        assertTrue(DayRings.of(mon, session(finished = true), emptyList(), walkAndAll, 5).isComplete)
        assertFalse(DayRings.of(mon, session(finished = true), emptyList(), walkAndAll.copy(walkDone = false), 5).isComplete)
        assertFalse(DayRings.of(mon, session(finished = true), emptyList(), walkAndAll.copy(mealsEaten = setOf(0, 1)), 5).isComplete)
        assertFalse(DayRings.of(mon, null, emptyList(), walkAndAll, 5).isComplete)
        // A tick left over for a meal position that no longer exists is not counted.
        assertEquals(2, DayRings.of(mon, null, emptyList(), DayChecks(false, setOf(0, 1, 9)), 5).mealsEaten)
    }

    @Test
    fun `saved ticks are read back by kind`() {
        val day = mon.date.toEpochDay()
        val checks = DayChecks.of(
            listOf(DailyCheck(day, DailyCheck.KIND_WALK), DailyCheck(day, DailyCheck.KIND_MEAL, 0), DailyCheck(day, DailyCheck.KIND_MEAL, 3)),
        )
        assertTrue(checks.walkDone)
        assertEquals(setOf(0, 3), checks.mealsEaten)
        assertEquals(DayChecks.None, DayChecks.of(emptyList()))
    }

    @Test
    fun `coach line follows what the user has done`() {
        assertEquals(CoachLine.FirstWorkout, TodayCoach.line(plan, mon, null, streak = 0, workoutsDoneInPlan = 0))
        assertEquals(CoachLine.InProgress, TodayCoach.line(plan, mon, session(false), 0, 0))
        assertEquals(CoachLine.DoneToday, TodayCoach.line(plan, mon, session(true), 1, 1))
        assertEquals(CoachLine.RestDay, TodayCoach.line(plan, tue, null, 3, 3))
        assertEquals(CoachLine.Streak, TodayCoach.line(plan, mon, null, 2, 2))
        assertEquals(CoachLine.KeepGoing, TodayCoach.line(plan, mon, null, 1, 1))
        assertEquals(CoachLine.FreshStart, TodayCoach.line(plan, mon, null, 0, 4))
        val lastWeekWorkout = plan.week(plan.weekCount).first { it.workout != null }
        assertEquals(CoachLine.FinalWeek, TodayCoach.line(plan, lastWeekWorkout, null, 5, 9))
    }

    @Test
    fun `week strip marks done, missed, today, planned and rest days`() {
        val wed = start.plusDays(2)
        val marks = WeekStrip.marks(plan, today = wed, doneDays = emptySet()).map { it.second }
        assertEquals(7, marks.size)
        assertEquals(DayMark.Missed, marks[0])
        assertEquals(DayMark.Rest, marks[1])
        assertEquals(DayMark.Today, marks[2])
        assertEquals(DayMark.Upcoming, marks[4])
        val doneMarks = WeekStrip.marks(plan, today = wed, doneDays = setOf(start, wed)).map { it.second }
        assertEquals(DayMark.Done, doneMarks[0])
        assertEquals(DayMark.Done, doneMarks[2])
    }
}
