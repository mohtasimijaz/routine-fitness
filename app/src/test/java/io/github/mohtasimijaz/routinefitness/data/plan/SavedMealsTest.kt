package io.github.mohtasimijaz.routinefitness.data.plan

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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate

class SavedMealsTest {

    private val profile = UserProfile(
        name = "Sara", sex = Sex.Female, ageYears = 26, heightCm = 163.0, weightKg = 61.0,
        heightUnit = HeightUnit.Cm, weightUnit = WeightUnit.Kg, goal = Goal.BuildMuscle, level = Level.Beginner,
        place = TrainingPlace.Home, equipment = setOf(Equipment.Dumbbells),
        trainingDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
        dietType = DietType.VegEggs, foodStyle = FoodStyle.Pakistani, planWeeks = 6,
        reminderTime = null, startDate = LocalDate.of(2026, 11, 16),
    )

    @Test
    fun `saved meals give exactly the same plan as building it again`() {
        val file = File.createTempFile("plan_meals", ".txt").apply { deleteOnExit() }
        val store = SavedMeals(file)
        val key = PlanGenerator.mealsKey(profile)
        val built = PlanGenerator.generate(profile)

        store.save(key, built.days.map { it.meals })
        val loaded = store.load(key)

        assertEquals(built.days.map { it.meals }, loaded)
        assertEquals(built, PlanGenerator.generate(profile, loaded))
    }

    @Test
    fun `meals saved for other answers are not used`() {
        val file = File.createTempFile("plan_meals", ".txt").apply { deleteOnExit() }
        val store = SavedMeals(file)
        store.save(PlanGenerator.mealsKey(profile), PlanGenerator.generate(profile).days.map { it.meals })

        val heavier = profile.copy(weightKg = 70.0)
        assertNotEquals(PlanGenerator.mealsKey(profile), PlanGenerator.mealsKey(heavier))
        assertNull(store.load(PlanGenerator.mealsKey(heavier)))
        // The name and reminder don't change the meals, so they keep the same saved file.
        assertEquals(PlanGenerator.mealsKey(profile), PlanGenerator.mealsKey(profile.copy(name = "Other")))
    }

    @Test
    fun `a missing or broken file is simply ignored`() {
        val file = File.createTempFile("plan_meals", ".txt").apply { deleteOnExit() }
        val key = PlanGenerator.mealsKey(profile)
        file.writeText("$key\nnot_a_meal*4,oats*x\n")
        assertNull(SavedMeals(file).load(key))
        file.delete()
        assertNull(SavedMeals(file).load(key))
    }
}
