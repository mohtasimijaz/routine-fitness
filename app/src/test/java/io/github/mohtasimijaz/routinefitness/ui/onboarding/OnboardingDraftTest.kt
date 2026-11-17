package io.github.mohtasimijaz.routinefitness.ui.onboarding

import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.HeightUnit
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class OnboardingDraftTest {

    private val complete = OnboardingDraft(
        name = "  Ali ",
        sex = Sex.Male,
        ageText = "30",
        heightCmText = "175",
        weightText = "78.4",
        goal = Goal.LoseWeight,
        level = Level.Beginner,
        place = TrainingPlace.Gym,
        equipment = setOf(Equipment.Dumbbells),
        trainingDays = OnboardingDraft.suggestedDays(Level.Beginner),
        dietType = DietType.NonVeg,
        foodStyle = FoodStyle.Mixed,
        planWeeks = 12,
    )

    @Test
    fun `Urdu and Arabic digits become normal digits`() {
        assertEquals("175", OnboardingDraft.cleanNumberInput("۱۷۵", allowDecimal = false, maxLength = 3))
        assertEquals("175", OnboardingDraft.cleanNumberInput("١٧٥", allowDecimal = false, maxLength = 3))
    }

    @Test
    fun `comma works as decimal point and only one point is kept`() {
        assertEquals("78.4", OnboardingDraft.cleanNumberInput("78,4", allowDecimal = true, maxLength = 5))
        assertEquals("78.45", OnboardingDraft.cleanNumberInput("78.4.5", allowDecimal = true, maxLength = 5))
        assertEquals("784", OnboardingDraft.cleanNumberInput("78.4", allowDecimal = false, maxLength = 3))
    }

    @Test
    fun `out of range values are rejected and flagged`() {
        val draft = OnboardingDraft(ageText = "12", heightCmText = "300", weightText = "20")
        assertNull(draft.ageYears)
        assertNull(draft.heightCm)
        assertNull(draft.weightKg)
        assertTrue(draft.ageError && draft.heightError && draft.weightError)
    }

    @Test
    fun `empty fields are not shown as errors`() {
        val draft = OnboardingDraft()
        assertFalse(draft.ageError || draft.heightError || draft.weightError)
    }

    @Test
    fun `switching units converts what was typed`() {
        val pounds = OnboardingDraft(weightText = "78.4").withWeightUnit(WeightUnit.Lb)
        assertEquals("172.8", pounds.weightText)
        assertEquals(78.4, pounds.weightKg!!, 0.05)

        val feet = OnboardingDraft(heightCmText = "175").withHeightUnit(HeightUnit.FeetInches)
        assertEquals("5", feet.heightFeetText)
        assertEquals("9", feet.heightInchesText)
        assertEquals(175.26, feet.heightCm!!, 0.01)
    }

    @Test
    fun `inches of 12 or more are not accepted`() {
        val draft = OnboardingDraft(heightUnit = HeightUnit.FeetInches, heightFeetText = "5", heightInchesText = "12")
        assertNull(draft.heightCm)
    }

    @Test
    fun `days follow the level until the user picks their own`() {
        val suggested = OnboardingDraft().withLevel(Level.Advanced)
        assertEquals(5, suggested.trainingDays.size)

        val chosen = suggested.withDayToggled(DayOfWeek.SATURDAY).withLevel(Level.Beginner)
        assertEquals(4, chosen.trainingDays.size)
        assertTrue(chosen.daysChosenByUser)
    }

    @Test
    fun `training days must be 3 to 6`() {
        assertFalse(OnboardingDraft(trainingDays = setOf(DayOfWeek.MONDAY)).isComplete(OnboardingPage.Days))
        assertFalse(OnboardingDraft(trainingDays = DayOfWeek.values().toSet()).isComplete(OnboardingPage.Days))
        assertTrue(complete.isComplete(OnboardingPage.Days))
    }

    @Test
    fun `finished answers become a profile`() {
        assertTrue(complete.isComplete(OnboardingPage.Review))
        val profile = complete.toProfile(LocalDate.of(2026, 11, 16))
        assertEquals("Ali", profile.name)
        assertEquals(30, profile.ageYears)
        assertEquals(78.4, profile.weightKg, 0.001)
        // Gym-only users don't keep home equipment.
        assertTrue(profile.equipment.isEmpty())
        // 12 weeks from Monday 16 Nov 2026 ends on Sunday 7 Feb 2027.
        assertEquals(LocalDate.of(2027, 2, 7), profile.endDate)
    }

    @Test
    fun `saved profile fills the setup screens again`() {
        val profile = complete.copy(weightUnit = WeightUnit.Kg).toProfile(LocalDate.of(2026, 11, 16))
        val again = OnboardingDraft.from(profile)
        assertEquals("78.4", again.weightText)
        assertEquals("175", again.heightCmText)
        assertEquals(profile, again.toProfile(profile.startDate))
    }

    @Test
    fun `a new plan starts with every answer empty, keeping only the units`() {
        val saved = complete.withWeightUnit(WeightUnit.Lb).toProfile(LocalDate.of(2026, 11, 16))
        val fresh = OnboardingDraft.from(saved).forNewPlan()
        // Cleared: the person's details too.
        assertEquals("", fresh.name)
        assertNull(fresh.sex)
        assertEquals("", fresh.ageText)
        assertEquals("", fresh.heightCmText)
        assertEquals("", fresh.weightText)
        assertFalse(fresh.isComplete(OnboardingPage.Body))
        // Cleared: every plan choice.
        assertNull(fresh.goal)
        assertNull(fresh.level)
        assertNull(fresh.place)
        assertTrue(fresh.equipment.isEmpty())
        assertTrue(fresh.trainingDays.isEmpty())
        assertFalse(fresh.daysChosenByUser)
        assertNull(fresh.dietType)
        assertNull(fresh.foodStyle)
        assertFalse(fresh.isComplete(OnboardingPage.PlanLength))
        assertFalse(fresh.isComplete(OnboardingPage.Reminder))
        assertFalse(fresh.isComplete(OnboardingPage.Review))
        // Kept: the kg/lb and cm/ft settings.
        assertEquals(WeightUnit.Lb, fresh.weightUnit)
        assertEquals(saved.heightUnit, fresh.heightUnit)
        // Opening the plan-length and reminder pages fills them with their starting values.
        val visited = fresh.visiting(OnboardingPage.PlanLength).visiting(OnboardingPage.Reminder)
        assertTrue(visited.isComplete(OnboardingPage.PlanLength) && visited.isComplete(OnboardingPage.Reminder))
    }

    @Test
    fun `there are 11 numbered steps`() {
        assertEquals(11, OnboardingPage.STEP_COUNT)
        assertEquals(10, OnboardingPage.PlanLength.stepNumber)
    }

    @Test
    fun `beginners picking more than 3 days get the 3-day tip`() {
        assertFalse(complete.beginnerHasManyDays) // Mon, Wed, Fri
        val five = complete.withDayToggled(DayOfWeek.TUESDAY).withDayToggled(DayOfWeek.SATURDAY)
        assertTrue(five.beginnerHasManyDays)
        // Not shown for other levels.
        assertFalse(five.withLevel(Level.Intermediate).beginnerHasManyDays)
        // One tap goes back to Mon, Wed, Fri.
        val back = five.withBeginnerDays()
        assertEquals(OnboardingDraft.suggestedDays(Level.Beginner), back.trainingDays)
        assertFalse(back.beginnerHasManyDays)
        assertTrue(back.daysChosenByUser)
    }
}
