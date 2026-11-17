package io.github.mohtasimijaz.routinefitness.ui.onboarding

import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.HeightUnit
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.ProfileLimits
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

/**
 * Every setup field, tried with every value the keyboard can produce (within the field's
 * length), so each boundary and each wrong input is checked, not just a few examples.
 */
class OnboardingFieldsTest {

    private val problems = mutableListOf<String>()
    private fun check(ok: Boolean, what: () -> String) {
        if (!ok && problems.size < 40) problems += what()
    }

    private fun done() = assertTrue(problems.joinToString("\n"), problems.isEmpty())

    private val complete = OnboardingDraft(
        name = "Ali", sex = Sex.Male, ageText = "30", heightCmText = "175", weightText = "78.4",
        goal = Goal.LoseWeight, level = Level.Beginner, place = TrainingPlace.Home, equipment = setOf(Equipment.Dumbbells),
        trainingDays = OnboardingDraft.suggestedDays(Level.Beginner), dietType = DietType.NonVeg, foodStyle = FoodStyle.Mixed,
    )

    @Test
    fun `age accepts exactly 18 to 80`() {
        for (n in 0..999) {
            val d = OnboardingDraft(ageText = n.toString())
            val ok = n in 18..80
            check((d.ageYears != null) == ok) { "age $n accepted=${d.ageYears != null}" }
            check(d.ageError == !ok) { "age $n error=${d.ageError}" }
        }
        check(OnboardingDraft(ageText = "").ageYears == null && !OnboardingDraft(ageText = "").ageError) { "empty age" }
        check(OnboardingDraft(ageText = "030").ageYears == 30) { "leading zero" }
        done()
    }

    @Test
    fun `height in cm accepts exactly 120 to 230`() {
        for (n in 0..999) {
            val d = OnboardingDraft(heightCmText = n.toString())
            val ok = n in 120..230
            check((d.heightCm != null) == ok) { "height $n cm accepted=${d.heightCm != null}" }
            check(d.heightError == !ok) { "height $n cm error=${d.heightError}" }
        }
        done()
    }

    @Test
    fun `height in feet and inches accepts 3 ft 11 in to 7 ft 7 in, the same range as 120 to 230 cm`() {
        for (feet in 0..9) for (inchesText in listOf("") + (0..15).map { it.toString() } + listOf("5.5", "11.9")) {
            val d = OnboardingDraft(heightUnit = HeightUnit.FeetInches, heightFeetText = feet.toString(), heightInchesText = inchesText)
            val inches = inchesText.toDoubleOrNull() ?: 0.0
            val total = feet * 12 + inches
            val ok = inches < 12 && total >= 47 && total <= 91
            check((d.heightCm != null) == ok) { "height $feet ft $inchesText in accepted=${d.heightCm != null}" }
            d.heightCm?.let { cm -> check(cm >= 120 && cm <= 230) { "$feet ft $inchesText in = $cm cm, outside the cm limits" } }
        }
        done()
    }

    @Test
    fun `weight accepts 35 to 250 kg, and the same range in lb`() {
        for (tenths in 0..9999) {
            val text = if (tenths % 10 == 0) (tenths / 10).toString() else String.format(Locale.US, "%.1f", tenths / 10.0)
            val v = tenths / 10.0
            val kgDraft = OnboardingDraft(weightText = text)
            check((kgDraft.weightKg != null) == (v >= 35 && v <= 250)) { "weight $text kg accepted=${kgDraft.weightKg != null}" }
            val lbDraft = OnboardingDraft(weightUnit = WeightUnit.Lb, weightText = text)
            // Whatever is accepted in lb must also be inside the kg limits used everywhere else (e.g. the weight log).
            lbDraft.weightKg?.let { kg ->
                check(kg >= ProfileLimits.WEIGHT_KG.first && kg <= ProfileLimits.WEIGHT_KG.last) { "$text lb = $kg kg, outside 35–250 kg" }
            }
        }
        done()
    }

    @Test
    fun `switching units keeps a valid value valid and close to what was typed`() {
        for (cm in ProfileLimits.HEIGHT_CM) {
            val ft = OnboardingDraft(heightCmText = cm.toString()).withHeightUnit(HeightUnit.FeetInches)
            check(ft.heightCm != null) { "$cm cm becomes ${ft.heightFeetText} ft ${ft.heightInchesText} in, which is rejected" }
            ft.heightCm?.let { check(abs(it - cm) <= 1.5) { "$cm cm becomes $it cm" } }
            val back = ft.withHeightUnit(HeightUnit.Cm)
            check(back.heightCm != null) { "$cm cm to ft/in and back becomes ${back.heightCmText} cm, which is rejected" }
            back.heightCm?.let { check(abs(it - cm) <= 1.5) { "$cm cm and back becomes $it cm" } }
        }
        for (tenths in 350..2500) {
            val kg = tenths / 10.0
            val lb = OnboardingDraft(weightText = OnboardingDraft.formatOneDecimal(kg)).withWeightUnit(WeightUnit.Lb)
            check(lb.weightKg != null) { "$kg kg becomes ${lb.weightText} lb, which is rejected" }
            lb.weightKg?.let { check(abs(it - kg) <= 0.06) { "$kg kg becomes $it kg in lb" } }
            val back = lb.withWeightUnit(WeightUnit.Kg)
            check(back.weightKg != null) { "$kg kg to lb and back becomes ${back.weightText} kg, which is rejected" }
            back.weightKg?.let { check(abs(it - kg) <= 0.1) { "$kg kg to lb and back becomes $it" } }
        }
        done()
    }

    @Test
    fun `typed junk is cleaned up and never crashes`() {
        val cases = mapOf(
            "abc" to "", " 3 0 " to "30", "-25" to "25", "1e3" to "13", "😀30" to "30", "٣٠" to "30", "۳۰" to "30",
            "7.5.5" to "7.55", "7,5" to "7.5", "٧٫٥" to "7.5", "" to "", "....." to ".", "00078.40" to "00078",
        )
        for ((raw, expected) in cases) {
            val out = OnboardingDraft.cleanNumberInput(raw, allowDecimal = true, maxLength = 5)
            check(out == expected) { "'$raw' became '$out', expected '$expected'" }
            // The cleaned text never crashes the checks.
            OnboardingDraft(ageText = out, heightCmText = out, weightText = out).let { it.ageError; it.heightError; it.weightError }
        }
        check(OnboardingDraft.cleanNumberInput("12.5", allowDecimal = false, maxLength = 3) == "125") { "no decimal point for whole numbers" }
        // "." alone or "5." must not crash and must not be accepted as a weight.
        check(OnboardingDraft(weightText = ".").weightKg == null) { "'.' accepted" }
        check(OnboardingDraft(weightText = "70.").weightKg == 70.0) { "'70.' not read as 70" }
        done()
    }

    @Test
    fun `name is trimmed and may be empty`() {
        val day = LocalDate.of(2026, 11, 16)
        assertEquals("Ali", complete.copy(name = "  Ali  ").toProfile(day).name)
        assertEquals("", complete.copy(name = "   ").toProfile(day).name)
        assertEquals("محتسم", complete.copy(name = "محتسم").toProfile(day).name)
        assertEquals("Zoë 🏋️", complete.copy(name = "Zoë 🏋️").toProfile(day).name)
    }

    @Test
    fun `every set of training days is checked`() {
        val week = DayOfWeek.values()
        for (mask in 0 until (1 shl 7)) {
            val days = week.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.toSet()
            val d = complete.copy(trainingDays = days)
            check(d.isComplete(OnboardingPage.Days) == (days.size in 3..6)) { "${days.size} days complete=${d.isComplete(OnboardingPage.Days)}" }
            if (days.size in 3..6) check(d.toProfile(LocalDate.of(2026, 11, 16)).trainingDays == days) { "days lost" }
        }
        done()
    }

    @Test
    fun `plan length, reminder time and the review page`() {
        for (w in 0..60) check(complete.copy(planWeeks = w).isComplete(OnboardingPage.PlanLength) == (w in 1..52)) { "plan weeks $w" }
        for (minute in 0 until 24 * 60) {
            val t = complete.copy(reminderMinuteOfDay = minute).toProfile(LocalDate.of(2026, 11, 16)).reminderTime
            check(t != null && t.hour * 60 + t.minute == minute) { "reminder minute $minute became $t" }
        }
        check(complete.copy(remindersOn = false).toProfile(LocalDate.of(2026, 11, 16)).reminderTime == null) { "reminder off" }
        // The plan can only be created when every answer is given.
        check(complete.isComplete(OnboardingPage.Review)) { "complete draft not complete" }
        listOf(
            complete.copy(sex = null), complete.copy(ageText = ""), complete.copy(heightCmText = "99"), complete.copy(weightText = ""),
            complete.copy(goal = null), complete.copy(level = null), complete.copy(place = null), complete.copy(trainingDays = emptySet()),
            complete.copy(dietType = null), complete.copy(foodStyle = null), complete.copy(planLengthChosen = false),
            complete.copy(reminderChosen = false),
        ).forEachIndexed { i, d -> check(!d.isComplete(OnboardingPage.Review)) { "missing answer #$i still lets the plan be created" } }
        done()
    }
}
