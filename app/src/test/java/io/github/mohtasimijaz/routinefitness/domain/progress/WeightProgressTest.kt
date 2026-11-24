package io.github.mohtasimijaz.routinefitness.domain.progress

import io.github.mohtasimijaz.routinefitness.data.log.WeightEntry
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
import io.github.mohtasimijaz.routinefitness.domain.plan.NutritionCalculator
import io.github.mohtasimijaz.routinefitness.domain.progress.BodyMassIndexRange.Position
import io.github.mohtasimijaz.routinefitness.domain.progress.WeightProgress.Aim
import io.github.mohtasimijaz.routinefitness.domain.progress.WeightProgress.Direction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class WeightProgressTest {

    private val start = LocalDate.of(2026, 11, 18)
    private fun day(n: Long) = start.plusDays(n).toEpochDay()

    private fun profile(goal: Goal = Goal.LoseWeight, weightKg: Double = 50.0, atMaintenance: Boolean = false) = UserProfile(
        name = "W", sex = Sex.Male, ageYears = 25, heightCm = 165.0, weightKg = weightKg,
        heightUnit = HeightUnit.Cm, weightUnit = WeightUnit.Kg, goal = goal, level = Level.Beginner,
        place = TrainingPlace.Home, equipment = setOf(Equipment.Dumbbells),
        trainingDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
        dietType = DietType.NonVeg, foodStyle = FoodStyle.Mixed, planWeeks = 8,
        reminderTime = null, startDate = start, buildMuscleAtMaintenance = atMaintenance,
    )

    @Test
    fun only_the_start_weight_before_any_weigh_in() {
        val p = WeightProgress.of(profile(), emptyList())
        assertEquals(50.0, p.startKg, 0.0)
        assertNull(p.latestKg)
        assertNull(p.changeKg)
        assertEquals(50.0, p.currentKg, 0.0)
        assertEquals(1, p.points.size)
    }

    @Test
    fun the_example_50_to_49_6_after_three_days() {
        val p = WeightProgress.of(profile(), listOf(WeightEntry(day(3), 49.6)))
        assertEquals(50.0, p.startKg, 0.0)
        assertEquals(49.6, p.latestKg!!, 0.0)
        assertEquals(-0.4, p.changeKg!!, 1e-9)
        assertEquals(3L, p.days)
        assertEquals(Direction.TowardsGoal, WeightProgress.direction(WeightProgress.aim(profile()), p.changeKg!!))
    }

    @Test
    fun latest_is_the_newest_weigh_in_and_the_start_stays_fixed() {
        val p = WeightProgress.of(profile(), listOf(WeightEntry(day(7), 49.5), WeightEntry(day(3), 49.8), WeightEntry(day(10), 49.2)))
        assertEquals(50.0, p.startKg, 0.0)
        assertEquals(49.2, p.latestKg!!, 0.0)
        assertEquals(day(10), p.latestEpochDay)
        assertEquals(listOf(day(0), day(3), day(7), day(10)), p.points.map { it.first })
    }

    @Test
    fun a_weigh_in_on_the_start_day_becomes_the_start() {
        val p = WeightProgress.of(profile(), listOf(WeightEntry(day(0), 50.3)))
        assertEquals(50.3, p.startKg, 0.0)
        assertNull(p.latestKg)
        val later = WeightProgress.of(profile(), listOf(WeightEntry(day(0), 50.3), WeightEntry(day(5), 50.0)))
        assertEquals(-0.3, later.changeKg!!, 1e-9)
    }

    @Test
    fun weigh_ins_from_an_earlier_plan_are_not_compared() {
        val p = WeightProgress.of(profile(), listOf(WeightEntry(day(-30), 55.0), WeightEntry(day(-2), 51.0)))
        assertEquals(50.0, p.startKg, 0.0)
        assertNull(p.latestKg)
        assertEquals(1, p.points.size)
    }

    @Test
    fun the_aim_follows_the_goal() {
        assertEquals(Aim.Lose, WeightProgress.aim(profile(Goal.LoseWeight)))
        assertEquals(Aim.Gain, WeightProgress.aim(profile(Goal.BuildMuscle)))
        assertEquals(Aim.Steady, WeightProgress.aim(profile(Goal.StayFit, weightKg = 60.0)))
        assertEquals(Aim.Steady, WeightProgress.aim(profile(Goal.BuildMuscle, weightKg = 60.0, atMaintenance = true)))
    }

    @Test
    fun direction_for_each_aim() {
        // Losing weight
        assertEquals(Direction.TowardsGoal, WeightProgress.direction(Aim.Lose, -0.4))
        assertEquals(Direction.AwayFromGoal, WeightProgress.direction(Aim.Lose, 0.4))
        assertEquals(Direction.Same, WeightProgress.direction(Aim.Lose, -0.1))
        assertEquals(Direction.Same, WeightProgress.direction(Aim.Lose, 0.0))
        // Building muscle: a drop is not progress
        assertEquals(Direction.TowardsGoal, WeightProgress.direction(Aim.Gain, 0.4))
        assertEquals(Direction.AwayFromGoal, WeightProgress.direction(Aim.Gain, -0.4))
        assertEquals(Direction.Same, WeightProgress.direction(Aim.Gain, 0.1))
        // Steady: within 1 kg either way is on plan
        assertEquals(Direction.TowardsGoal, WeightProgress.direction(Aim.Steady, -0.9))
        assertEquals(Direction.TowardsGoal, WeightProgress.direction(Aim.Steady, 1.0))
        assertEquals(Direction.AwayFromGoal, WeightProgress.direction(Aim.Steady, 1.4))
        assertEquals(Direction.AwayFromGoal, WeightProgress.direction(Aim.Steady, -1.4))
    }

    @Test
    fun body_mass_index_healthy_range_is_18_5_to_24_9() {
        assertEquals(18.5, BodyMassIndexRange.HEALTHY_MIN, 0.0)
        assertEquals(24.9, BodyMassIndexRange.HEALTHY_MAX, 0.0)
        assertEquals(Position.Below, BodyMassIndexRange.position(18.2))
        assertEquals(Position.Below, BodyMassIndexRange.position(18.44))
        assertEquals(Position.Healthy, BodyMassIndexRange.position(18.45)) // shown as 18.5
        assertEquals(Position.Healthy, BodyMassIndexRange.position(22.0))
        assertEquals(Position.Healthy, BodyMassIndexRange.position(24.94)) // shown as 24.9
        assertEquals(Position.Above, BodyMassIndexRange.position(24.95)) // shown as 25.0
        assertEquals(Position.Above, BodyMassIndexRange.position(31.0))
    }

    @Test
    fun the_screenshot_person_is_just_below_the_range() {
        // 49.7 kg showed Body Mass Index 18.2 on the phone; at 165 cm it is about 18.3.
        val bmi = NutritionCalculator.bodyMassIndex(49.7, 165.0)
        assertEquals(18.3, bmi, 0.1)
        assertEquals(Position.Below, BodyMassIndexRange.position(bmi))
    }
}
