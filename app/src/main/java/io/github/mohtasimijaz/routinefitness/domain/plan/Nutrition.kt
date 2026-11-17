package io.github.mohtasimijaz.routinefitness.domain.plan

import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Daily food targets. */
data class NutritionTargets(
    /** Energy the body uses at complete rest. */
    val bmrKcal: Int,
    /** Energy to keep the current weight with this much training. */
    val maintenanceKcal: Int,
    val kcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
)

/**
 * The approved calorie rules (notes/fitness-content-v1.md, Part 3 and notes/plan-brain-6c.md).
 * All plain maths, so it is easy to check by hand.
 */
object NutritionCalculator {

    const val MIN_KCAL_MEN = 1500
    const val MIN_KCAL_WOMEN = 1200
    private const val FAT_SHARE = 0.28
    /** US Dietary Reference Intakes (AMDR): protein 10–35% of calories. */
    const val MAX_PROTEIN_SHARE = 0.35
    /** BMI 30 is where "well above a healthy weight" (obesity) starts. */
    private const val PROTEIN_CAP_BMI = 30.0

    /** Mifflin-St Jeor. */
    fun bmr(sex: Sex, weightKg: Double, heightCm: Double, ageYears: Int): Double {
        val base = 10 * weightKg + 6.25 * heightCm - 5 * ageYears
        return when (sex) {
            Sex.Male -> base + 5
            Sex.Female -> base - 161
        }
    }

    fun activityFactor(trainingDaysPerWeek: Int): Double = when {
        trainingDaysPerWeek <= 3 -> 1.375
        trainingDaysPerWeek <= 5 -> 1.55
        else -> 1.725
    }

    /**
     * Body Mass Index: weight (kg) divided by height (m) squared. A quick weight-for-height check
     * (WHO); it does not tell muscle from fat.
     */
    fun bodyMassIndex(weightKg: Double, heightCm: Double): Double {
        val heightM = heightCm / 100
        return weightKg / (heightM * heightM)
    }

    /** From a Body Mass Index of 30, "Build muscle" offers to keep calories at what the body uses. */
    const val MAINTENANCE_TIP_BMI = 30.0

    /** The goal factor for this person: "Build muscle" at maintenance uses no extra calories. */
    fun goalFactor(profile: UserProfile): Double =
        if (profile.goal == Goal.BuildMuscle && profile.buildMuscleAtMaintenance) 1.00 else goalFactor(profile.goal)

    fun goalFactor(goal: Goal): Double = when (goal) {
        Goal.LoseWeight -> 0.80
        Goal.BuildMuscle -> 1.10
        Goal.StayFit -> 1.00
    }

    /**
     * ISSN 2017 (Jäger et al.): 1.4–2.0 g/kg a day for people who exercise. Weight loss uses
     * 1.8 (not 1.6) because more protein in a calorie deficit helps keep muscle
     * (Helms et al. 2014; 2024 meta-analysis: >1.3 g/kg protects muscle during weight loss).
     */
    fun proteinPerKg(goal: Goal): Double = when (goal) {
        Goal.BuildMuscle -> 2.0
        Goal.LoseWeight -> 1.8
        Goal.StayFit -> 1.6
    }

    /**
     * Protein is worked out from body weight, but never from more than the
     * weight at BMI 30. This only affects people well above a healthy weight,
     * who would otherwise get unrealistic targets.
     */
    fun proteinWeightKg(weightKg: Double, heightCm: Double): Double {
        val heightM = heightCm / 100
        return min(weightKg, PROTEIN_CAP_BMI * heightM * heightM)
    }

    fun targets(profile: UserProfile): NutritionTargets {
        val bmr = bmr(profile.sex, profile.weightKg, profile.heightCm, profile.ageYears)
        val maintenance = bmr * activityFactor(profile.trainingDays.size)
        // calorieAdjustmentKcal: small changes the user accepted after weight check-ins (CalorieCheck).
        val kcal = max(floorKcal(profile.sex), roundToNearest50(maintenance * goalFactor(profile)) + profile.calorieAdjustmentKcal)

        val proteinByWeight = proteinPerKg(profile.goal) * proteinWeightKg(profile.weightKg, profile.heightCm)
        // Only matters for small, low-calorie targets: protein stays within 35% of calories.
        val proteinG = min(proteinByWeight, kcal * MAX_PROTEIN_SHARE / 4).roundToInt()
        val fatG = (kcal * FAT_SHARE / 9).roundToInt()
        val carbsG = max(0, ((kcal - proteinG * 4 - fatG * 9) / 4.0).roundToInt())

        return NutritionTargets(
            bmrKcal = bmr.roundToInt(),
            maintenanceKcal = maintenance.roundToInt(),
            kcal = kcal,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
        )
    }

    /** The lowest daily target the app ever sets (2013 AHA/ACC/TOS guideline: 1,500 men, 1,200 women). */
    fun floorKcal(sex: Sex): Int = if (sex == Sex.Male) MIN_KCAL_MEN else MIN_KCAL_WOMEN

    fun roundToNearest50(value: Double): Int = (value / 50).roundToInt() * 50
}
