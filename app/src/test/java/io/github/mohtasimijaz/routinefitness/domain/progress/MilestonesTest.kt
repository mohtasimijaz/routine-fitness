package io.github.mohtasimijaz.routinefitness.domain.progress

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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class MilestonesTest {

    // Mon/Wed/Fri, 4 weeks from Monday 16 Nov 2026 (12 workouts).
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
    private val workoutDays = plan.days.filter { it.workout != null }.map { it.date }

    private fun celebrate(date: LocalDate, before: Set<LocalDate>, counted: Boolean = true) =
        Milestones.celebrate(plan, date, counted, before, before)

    @Test
    fun `first workout earns the first badge and starts a streak`() {
        val c = celebrate(workoutDays[0], emptySet())
        assertEquals(listOf(Badge.FirstWorkout), c.newBadges)
        assertEquals(1, c.streak)
        assertFalse("a streak of one is not a record", c.newBestStreak)
        assertEquals(Badge.Workouts5, c.nextBadge)
    }

    @Test
    fun `nothing done means nothing is celebrated`() {
        val c = celebrate(workoutDays[0], emptySet(), counted = false)
        assertFalse(c.counted)
        assertTrue(c.newBadges.isEmpty())
        assertEquals(0, c.streak)
        assertEquals(0, c.totalWorkouts)
    }

    @Test
    fun `a full first week earns perfect week, and the fifth workout its badge`() {
        val week1 = workoutDays.take(2).toSet()
        assertEquals(listOf(Badge.PerfectWeek), celebrate(workoutDays[2], week1).newBadges)
        val four = workoutDays.take(4).toSet()
        assertEquals(listOf(Badge.Workouts5), celebrate(workoutDays[4], four).newBadges)
    }

    @Test
    fun `badges already earned are not shown again`() {
        val week1 = workoutDays.take(3).toSet()
        val c = celebrate(workoutDays[3], week1)
        assertFalse(Badge.PerfectWeek in c.newBadges)
        assertFalse(Badge.FirstWorkout in c.newBadges)
    }

    @Test
    fun `half and whole plan, several badges at once are sorted rarest first`() {
        val five = workoutDays.take(5).toSet()
        // 6 of 12 = half; also the 2nd full week.
        assertTrue(Badge.HalfPlan in celebrate(workoutDays[5], five).newBadges)
        val eleven = workoutDays.take(11).toSet()
        val last = celebrate(workoutDays[11], eleven)
        assertEquals(Badge.FullPlan, last.newBadges.first())
    }

    @Test
    fun `best streak only counts a new record`() {
        // Done 1,2,3; missed 4; then 5,6 → streak 2, best before 3: not a record.
        val before = setOf(workoutDays[0], workoutDays[1], workoutDays[2], workoutDays[4])
        val c = celebrate(workoutDays[5], before)
        assertEquals(2, c.streak)
        assertFalse(c.newBestStreak)
        assertEquals(3, Milestones.bestStreak(plan, before, workoutDays[5]))
        // Done 1,2 → the 3rd makes 3 in a row, a new best.
        assertTrue(celebrate(workoutDays[2], workoutDays.take(2).toSet()).newBestStreak)
    }

    @Test
    fun `redoing a day already finished adds nothing`() {
        val before = workoutDays.take(3).toSet()
        val c = celebrate(workoutDays[2], before)
        assertTrue(c.newBadges.isEmpty())
        assertEquals(3, c.totalWorkouts)
    }

    @Test
    fun `the shelf shows every badge once, with the day it was earned`() {
        val done = workoutDays.take(5).toSet()
        val shelf = Milestones.overview(plan, done, done, today = workoutDays[4])
        assertEquals(Badge.entries.toSet(), shelf.map { it.badge }.toSet())
        assertEquals(Badge.entries.size, shelf.size)
        val byBadge = shelf.associateBy { it.badge }
        assertEquals(workoutDays[0], byBadge.getValue(Badge.FirstWorkout).earnedOn)
        assertEquals(workoutDays[2], byBadge.getValue(Badge.PerfectWeek).earnedOn) // 3rd workout finished week 1
        assertEquals(workoutDays[4], byBadge.getValue(Badge.Workouts5).earnedOn)
        assertFalse(byBadge.getValue(Badge.Workouts10).earned)
        assertEquals(5, byBadge.getValue(Badge.Workouts10).progress)
        assertEquals(10, byBadge.getValue(Badge.Workouts10).target)
        assertEquals(6, byBadge.getValue(Badge.HalfPlan).target) // half of 12
        assertEquals(12, byBadge.getValue(Badge.FullPlan).target)
    }

    @Test
    fun `before any workout nothing is earned and progress is zero`() {
        val shelf = Milestones.overview(plan, emptySet(), emptySet(), today = start)
        assertTrue(shelf.none { it.earned })
        assertTrue(shelf.all { it.progress == 0 && it.target > 0 })
    }

    @Test
    fun `a future day's workout done early shows the day it was really done`() {
        val done = workoutDays.take(5).toSet()
        val realDay = workoutDays[3]
        // The 5th workout (next plan day) was done early, on the same day as the 4th.
        val shelf = Milestones.overview(plan, done, done, today = realDay, finishedOn = mapOf(workoutDays[4] to realDay))
        assertEquals(realDay, shelf.first { it.badge == Badge.Workouts5 }.earnedOn)
    }
}
