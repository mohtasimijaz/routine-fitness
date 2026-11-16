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
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class ProgressStatsTest {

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
    private val mon = start
    private val wed = start.plusDays(2)
    private val fri = start.plusDays(4)
    private val nextMon = start.plusDays(7)

    @Test
    fun `nothing done yet`() {
        val s = Progress.stats(plan, emptyList(), today = wed)
        assertEquals(0, s.workoutsDone)
        assertEquals(0, s.streak)
        assertEquals(12, s.planWorkouts)
        assertEquals(3, s.weekWorkouts)
    }

    @Test
    fun `rest days do not break the streak, today counts once done`() {
        val done = listOf(FinishedWorkout(mon, 40), FinishedWorkout(wed, 35))
        // Thursday is a rest day: streak still 2.
        assertEquals(2, Progress.stats(plan, done, today = wed.plusDays(1)).streak)
        // Friday not done yet, but it's today: still 2.
        assertEquals(2, Progress.stats(plan, done, today = fri).streak)
        // Friday done: 3.
        assertEquals(3, Progress.stats(plan, done + FinishedWorkout(fri, 30), today = fri).streak)
        // Friday missed, now next Monday: streak broken.
        assertEquals(0, Progress.stats(plan, done, today = nextMon).streak)
    }

    @Test
    fun `totals and completion`() {
        val done = listOf(FinishedWorkout(mon, 40), FinishedWorkout(wed, 35), FinishedWorkout(fri, 30))
        val s = Progress.stats(plan, done, today = fri)
        assertEquals(3, s.workoutsDone)
        assertEquals(105, s.minutesTrained)
        assertEquals(3, s.weekWorkoutsDone)
        assertEquals(3, s.planWorkoutsDone)
        assertEquals(25, s.planPercent)
    }
}
