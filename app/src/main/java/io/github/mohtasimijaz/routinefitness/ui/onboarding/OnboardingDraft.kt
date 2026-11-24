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
import io.github.mohtasimijaz.routinefitness.data.profile.Units
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.data.profile.WeightUnit
import java.io.Serializable
import java.math.RoundingMode
import io.github.mohtasimijaz.routinefitness.domain.plan.NutritionCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

/** The pages of the setup flow, in order. */
enum class OnboardingPage {
    Welcome, Language, Name, Body, Goal, Level, Place, Days, Diet, Food, PlanLength, Reminder, Review;

    /** "Step N of 11" number, or null for the welcome and review pages. */
    val stepNumber: Int? get() = if (this == Welcome || this == Review) null else ordinal

    companion object {
        val STEP_COUNT = entries.count { it.stepNumber != null }
    }
}

/**
 * Answers while the user is still going through setup. Number fields are kept
 * as the text the user typed, so half-typed values are never lost or "corrected".
 * Serializable so the answers survive screen rotation and the app being closed by Android.
 */
data class OnboardingDraft(
    val name: String = "",
    val sex: Sex? = null,
    val ageText: String = "",
    val heightUnit: HeightUnit = HeightUnit.Cm,
    val heightCmText: String = "",
    val heightFeetText: String = "",
    val heightInchesText: String = "",
    val weightUnit: WeightUnit = WeightUnit.Kg,
    val weightText: String = "",
    val goal: Goal? = null,
    val level: Level? = null,
    val place: TrainingPlace? = null,
    val equipment: Set<Equipment> = emptySet(),
    val trainingDays: Set<DayOfWeek> = emptySet(),
    /** True once the user changed the training days themselves (stop suggesting). */
    val daysChosenByUser: Boolean = false,
    val dietType: DietType? = null,
    val foodStyle: FoodStyle? = null,
    val planWeeks: Int = 12,
    val remindersOn: Boolean = true,
    /** False until the plan-length page has been opened (a new plan after "Delete plan" starts empty). */
    val planLengthChosen: Boolean = true,
    /** False until the reminder page has been opened (a new plan after "Delete plan" starts empty). */
    val reminderChosen: Boolean = true,
    val reminderMinuteOfDay: Int = 7 * 60,
    /** The person chose "Build muscle" without extra calories (see [showsMaintenanceTip]). */
    val buildAtMaintenance: Boolean = false,
) : Serializable {

    // ---- Parsed values (null while empty or out of the safe range) ----

    val ageYears: Int? get() = ageText.toIntOrNull()?.takeIf { it in ProfileLimits.AGE_YEARS }

    val heightCm: Double?
        get() = when (heightUnit) {
            HeightUnit.Cm -> heightCmText.toDoubleOrNull()
                ?.takeIf { it >= ProfileLimits.HEIGHT_CM.first && it <= ProfileLimits.HEIGHT_CM.last }
            HeightUnit.FeetInches -> totalInches?.let(ProfileLimits::heightCmFromInches)
        }

    val weightKg: Double?
        get() {
            val value = weightText.toDoubleOrNull() ?: return null
            return ProfileLimits.weightKgOrNull(
                when (weightUnit) {
                    WeightUnit.Kg -> value
                    WeightUnit.Lb -> value / Units.LB_PER_KG
                },
            )
        }

    private val totalInches: Double?
        get() {
            val feet = heightFeetText.toIntOrNull() ?: return null
            val inches = if (heightInchesText.isBlank()) 0.0 else heightInchesText.toDoubleOrNull() ?: return null
            if (inches >= 12) return null
            return feet * 12 + inches
        }

    /** Body Mass Index from the typed height and weight, or null until both are valid. */
    val bodyMassIndex: Double?
        get() {
            val cm = heightCm ?: return null
            val kg = weightKg ?: return null
            return NutritionCalculator.bodyMassIndex(kg, cm)
        }

    /**
     * "Build muscle" with a Body Mass Index of 30 or more: the goal page suggests building muscle
     * without extra calories. The person decides; a muscular person can keep the extra calories.
     */
    val showsMaintenanceTip: Boolean
        get() = goal == Goal.BuildMuscle && (bodyMassIndex ?: 0.0) >= NutritionCalculator.MAINTENANCE_TIP_BMI

    /** Body Mass Index under 18.5 (WHO): "Lose weight" isn't offered, and the plan adds calories (NHS). */
    val isUnderweight: Boolean
        get() = (bodyMassIndex ?: Double.MAX_VALUE) < NutritionCalculator.UNDERWEIGHT_BELOW_BMI

    /** The goals this person can choose: no "Lose weight" when underweight. */
    val allowedGoals: List<Goal>
        get() = Goal.entries.filter { it != Goal.LoseWeight || !isUnderweight }

    /** "Stay fit" with a Body Mass Index of 25 or more: a friendly note that "Lose weight" is also there. */
    val showsOverweightStayFitTip: Boolean
        get() = goal == Goal.StayFit && (bodyMassIndex ?: 0.0) >= NutritionCalculator.OVERWEIGHT_FROM_BMI

    // ---- Field errors: only shown once something has been typed ----

    val ageError: Boolean get() = ageText.isNotBlank() && ageYears == null

    val heightError: Boolean
        get() = when (heightUnit) {
            HeightUnit.Cm -> heightCmText.isNotBlank()
            HeightUnit.FeetInches -> heightFeetText.isNotBlank()
        } && heightCm == null

    val weightError: Boolean get() = weightText.isNotBlank() && weightKg == null

    // ---- Is each page answered? ----

    fun isComplete(page: OnboardingPage): Boolean = when (page) {
        OnboardingPage.Welcome, OnboardingPage.Language, OnboardingPage.Name -> true
        OnboardingPage.Body -> sex != null && ageYears != null && heightCm != null && weightKg != null
        OnboardingPage.Goal -> goal != null && goal in allowedGoals
        OnboardingPage.Level -> level != null
        OnboardingPage.Place -> place != null
        OnboardingPage.Days -> trainingDays.size in ProfileLimits.TRAINING_DAYS
        OnboardingPage.Diet -> dietType != null
        OnboardingPage.Food -> foodStyle != null
        OnboardingPage.PlanLength -> planLengthChosen && planWeeks in ProfileLimits.PLAN_WEEKS
        OnboardingPage.Reminder -> reminderChosen
        OnboardingPage.Review -> OnboardingPage.entries.all { it == OnboardingPage.Review || isComplete(it) }
    }

    // ---- Changes ----

    /** Switch weight unit and convert what was typed, so the user doesn't retype it. */
    fun withWeightUnit(unit: WeightUnit): OnboardingDraft {
        if (unit == weightUnit) return this
        val value = weightText.toDoubleOrNull() ?: return copy(weightUnit = unit)
        val converted = when (unit) {
            WeightUnit.Lb -> value * Units.LB_PER_KG
            WeightUnit.Kg -> value / Units.LB_PER_KG
        }
        return copy(weightUnit = unit, weightText = formatOneDecimal(converted))
    }

    /** Switch height unit and convert what was typed. */
    fun withHeightUnit(unit: HeightUnit): OnboardingDraft {
        if (unit == heightUnit) return this
        return when (unit) {
            HeightUnit.FeetInches -> {
                val cm = heightCmText.toDoubleOrNull() ?: return copy(heightUnit = unit)
                val (feet, inches) = cmToFeetInches(cm)
                copy(heightUnit = unit, heightFeetText = feet.toString(), heightInchesText = inches.toString())
            }
            HeightUnit.Cm -> {
                val inches = totalInches ?: return copy(heightUnit = unit)
                // A valid height stays valid: 7 ft 7 in is 231.1 cm, but counts as 230 cm (see ProfileLimits).
                val cm = heightCm ?: (inches * Units.CM_PER_INCH)
                copy(heightUnit = unit, heightCmText = cm.roundToInt().toString())
            }
        }
    }

    /** Training days follow the level until the user picks days themselves. */
    fun withLevel(level: Level): OnboardingDraft =
        if (daysChosenByUser) copy(level = level) else copy(level = level, trainingDays = suggestedDays(level))

    /**
     * A beginner picked more training days than advised. ACSM 2009 (Progression models in
     * resistance training): novices train 2–3 days a week, so the app suggests 3 days.
     * It is only advice; the user can keep their days.
     */
    val beginnerHasManyDays: Boolean
        get() = level == Level.Beginner && trainingDays.size > BEGINNER_ADVISED_DAYS

    /** Switches to the 3 days suggested for beginners (Mon, Wed, Fri). */
    fun withBeginnerDays(): OnboardingDraft =
        copy(trainingDays = suggestedDays(Level.Beginner), daysChosenByUser = true)

    fun withDayToggled(day: DayOfWeek): OnboardingDraft = copy(
        trainingDays = if (day in trainingDays) trainingDays - day else trainingDays + day,
        daysChosenByUser = true,
    )

    fun withEquipmentToggled(item: Equipment): OnboardingDraft =
        copy(equipment = if (item in equipment) equipment - item else equipment + item)

    /** Builds the final answers. Only call when [isComplete] is true for [OnboardingPage.Review]. */
    fun toProfile(startDate: LocalDate): UserProfile = UserProfile(
        name = name.trim(),
        sex = checkNotNull(sex),
        ageYears = checkNotNull(ageYears),
        heightCm = checkNotNull(heightCm),
        weightKg = checkNotNull(weightKg),
        heightUnit = heightUnit,
        weightUnit = weightUnit,
        goal = checkNotNull(goal),
        level = checkNotNull(level),
        place = checkNotNull(place),
        // Gym-only users don't need home equipment.
        equipment = if (checkNotNull(place).usesHomeEquipment) equipment else emptySet(),
        trainingDays = trainingDays,
        dietType = checkNotNull(dietType),
        foodStyle = checkNotNull(foodStyle),
        planWeeks = planWeeks,
        reminderTime = if (remindersOn) LocalTime.of(reminderMinuteOfDay / 60, reminderMinuteOfDay % 60) else null,
        startDate = startDate,
        // Only when the tip applies (if the goal or body changed, the choice no longer counts).
        buildMuscleAtMaintenance = buildAtMaintenance && showsMaintenanceTip,
    )

    /**
     * For "Start a new plan": every answer starts empty again (name, body, goal, days, food...),
     * so the person answers each question afresh. Only the kg/lb and cm/ft choices are kept,
     * because they are app settings, not answers.
     */
    fun forNewPlan(): OnboardingDraft = OnboardingDraft(
        heightUnit = heightUnit,
        weightUnit = weightUnit,
        planLengthChosen = false,
        reminderChosen = false,
    )

    /** Opening a page counts as choosing it: its starting value (e.g. 12 weeks) is then shown and used. */
    fun visiting(page: OnboardingPage): OnboardingDraft = when (page) {
        OnboardingPage.PlanLength -> if (planLengthChosen) this else copy(planLengthChosen = true)
        OnboardingPage.Reminder -> if (reminderChosen) this else copy(reminderChosen = true)
        else -> this
    }

    companion object {

        /** ACSM 2009: 2–3 strength days a week for novices. */
        const val BEGINNER_ADVISED_DAYS = 3

        /** Prefills the setup screens with saved answers, for "Change your answers". */
        fun from(profile: UserProfile): OnboardingDraft {
            val (feet, inches) = cmToFeetInches(profile.heightCm)
            val weightInUnit = when (profile.weightUnit) {
                WeightUnit.Kg -> profile.weightKg
                WeightUnit.Lb -> profile.weightKg * Units.LB_PER_KG
            }
            return OnboardingDraft(
                name = profile.name,
                sex = profile.sex,
                ageText = profile.ageYears.toString(),
                heightUnit = profile.heightUnit,
                heightCmText = profile.heightCm.roundToInt().toString(),
                heightFeetText = feet.toString(),
                heightInchesText = inches.toString(),
                weightUnit = profile.weightUnit,
                weightText = formatOneDecimal(weightInUnit),
                goal = profile.goal,
                level = profile.level,
                place = profile.place,
                equipment = profile.equipment,
                trainingDays = profile.trainingDays,
                daysChosenByUser = true,
                dietType = profile.dietType,
                foodStyle = profile.foodStyle,
                planWeeks = profile.planWeeks,
                remindersOn = profile.reminderTime != null,
                reminderMinuteOfDay = profile.reminderTime?.let { it.hour * 60 + it.minute } ?: (7 * 60),
                buildAtMaintenance = profile.buildMuscleAtMaintenance,
            )
        }

        /** Sensible starting days with rest days spread through the week. */
        fun suggestedDays(level: Level): Set<DayOfWeek> = when (level) {
            Level.Beginner -> setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
            Level.Intermediate -> setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
            Level.Advanced -> setOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY,
            )
        }

        fun cmToFeetInches(cm: Double): Pair<Int, Int> {
            val totalInches = (cm / Units.CM_PER_INCH).roundToInt()
            return totalInches / 12 to totalInches % 12
        }

        /** "78.4", or "78" when there is nothing after the point. Always Western digits. */
        fun formatOneDecimal(value: Double): String =
            value.toBigDecimal().setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

        /**
         * Cleans up typed numbers: turns Urdu/Arabic digits (۱۲۳ / ١٢٣) into 1 2 3,
         * accepts "," or "٫" as the decimal point, and keeps at most [maxLength] characters.
         */
        fun cleanNumberInput(raw: String, allowDecimal: Boolean, maxLength: Int): String {
            val out = StringBuilder()
            var hasPoint = false
            for (char in raw) {
                val normalized = when (char) {
                    in '0'..'9' -> char
                    in '٠'..'٩' -> '0' + (char - '٠')
                    in '۰'..'۹' -> '0' + (char - '۰')
                    '.', ',', '٫' -> if (allowDecimal && !hasPoint) '.'.also { hasPoint = true } else null
                    else -> null
                } ?: continue
                out.append(normalized)
            }
            return out.toString().take(maxLength)
        }
    }
}
