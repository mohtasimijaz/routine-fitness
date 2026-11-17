package io.github.mohtasimijaz.routinefitness.data.profile

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * An answer that is saved on the phone. [key] is what gets stored,
 * so it must never change once the app is released (the enum name may).
 */
interface StoredChoice {
    val key: String
}

inline fun <reified T> choiceFromKey(key: String?): T? where T : Enum<T>, T : StoredChoice =
    enumValues<T>().firstOrNull { it.key == key }

/** Needed only for the calorie formula (Mifflin-St Jeor uses different constants). */
enum class Sex(override val key: String) : StoredChoice {
    Male("male"),
    Female("female"),
}

enum class Goal(override val key: String) : StoredChoice {
    LoseWeight("lose_weight"),
    BuildMuscle("build_muscle"),
    StayFit("stay_fit"),
}

enum class Level(override val key: String) : StoredChoice {
    Beginner("beginner"),
    Intermediate("intermediate"),
    Advanced("advanced"),
}

enum class TrainingPlace(override val key: String) : StoredChoice {
    Home("home"),
    Gym("gym"),
    Both("both");

    /** Home and Both workouts depend on what equipment the user has at home. */
    val usesHomeEquipment: Boolean get() = this != Gym
}

/** Home equipment. Having none of these means bodyweight-only home workouts. */
enum class Equipment(override val key: String) : StoredChoice {
    Dumbbells("dumbbells"),
    ResistanceBand("resistance_band"),
    PullUpBar("pull_up_bar"),
}

enum class DietType(override val key: String) : StoredChoice {
    Veg("veg"),
    VegEggs("veg_eggs"),
    NonVeg("non_veg"),
}

enum class FoodStyle(override val key: String) : StoredChoice {
    Pakistani("pakistani"),
    International("international"),
    Mixed("mixed"),
}

enum class WeightUnit(override val key: String) : StoredChoice {
    Kg("kg"),
    Lb("lb"),
}

enum class HeightUnit(override val key: String) : StoredChoice {
    Cm("cm"),
    FeetInches("ft_in"),
}

/**
 * Everything the user told us during setup. Body measurements are always
 * kept in metric; the units are only remembered for showing them back.
 */
data class UserProfile(
    val name: String,
    val sex: Sex,
    val ageYears: Int,
    val heightCm: Double,
    val weightKg: Double,
    val heightUnit: HeightUnit,
    val weightUnit: WeightUnit,
    val goal: Goal,
    val level: Level,
    val place: TrainingPlace,
    val equipment: Set<Equipment>,
    val trainingDays: Set<DayOfWeek>,
    val dietType: DietType,
    val foodStyle: FoodStyle,
    val planWeeks: Int,
    /** Daily reminder time, or null when reminders are off. */
    val reminderTime: LocalTime?,
    val startDate: LocalDate,
    /** False after "Delete plan": the person's details stay, but there is no plan until a new one is made. */
    val planActive: Boolean = true,
    /** Change to the daily calories after weight check-ins (see CalorieCheck); 0 = the formula's value. */
    val calorieAdjustmentKcal: Int = 0,
    /** Weigh-ins from this day count for the next calorie check (null = from the plan's second week). */
    val calorieCheckFrom: LocalDate? = null,
    /**
     * When this plan was made (System.currentTimeMillis). Workouts started before it belong to an
     * older plan, so they never count as this plan's workouts, even on the same day.
     * 0 for plans made before this was saved: then every workout counts, as before.
     */
    val planCreatedAtMillis: Long = 0,
    /**
     * "Build muscle" without extra calories (eat what the body uses). Offered when the Body Mass Index
     * is 30 or more: building muscle while losing some fat at the same time (body recomposition).
     */
    val buildMuscleAtMaintenance: Boolean = false,
) {
    /** Last day of the plan (a 1-week plan started on a Monday ends on Sunday). */
    val endDate: LocalDate get() = startDate.plusDays(planWeeks * 7L - 1)
}

/** Safe ranges for the setup answers. The app is designed for adults. */
object ProfileLimits {
    val AGE_YEARS = 18..80
    val HEIGHT_CM = 120..230
    val HEIGHT_INCHES = 47..91 // 3 ft 11 in to 7 ft 7 in: the same range as 120–230 cm
    val WEIGHT_KG = 35..250
    val WEIGHT_LB = 78..551 // the same range as 35–250 kg (shown in the error message)

    /**
     * A height typed in feet and inches, in cm, or null if outside the allowed range.
     * 3 ft 11 in (119.4 cm) and 7 ft 7 in (231.1 cm) are the nearest whole inches to the cm limits,
     * so they count as 120 and 230 cm. This way switching units never turns a valid height into an error.
     */
    fun heightCmFromInches(inches: Double): Double? =
        inches.takeIf { it >= HEIGHT_INCHES.first && it <= HEIGHT_INCHES.last }
            ?.let { (it * Units.CM_PER_INCH).coerceIn(HEIGHT_CM.first.toDouble(), HEIGHT_CM.last.toDouble()) }

    /**
     * A weight in kg, or null if outside 35–250 kg. Weights typed in lb are converted first, and anything
     * that rounds to 35.0–250.0 kg counts (e.g. 551.2 lb = 250.02 kg is 250 kg), so the same limits apply
     * in both units, in setup and in the weight log.
     */
    fun weightKgOrNull(kg: Double): Double? =
        kg.takeIf { it >= WEIGHT_KG.first - 0.05 && it <= WEIGHT_KG.last + 0.05 }
            ?.coerceIn(WEIGHT_KG.first.toDouble(), WEIGHT_KG.last.toDouble())
    val TRAINING_DAYS = 3..6
    val PLAN_WEEKS = 1..52
}

/** Unit conversions used when the user switches between metric and imperial. */
object Units {
    const val CM_PER_INCH = 2.54
    const val LB_PER_KG = 2.2046226218
}
