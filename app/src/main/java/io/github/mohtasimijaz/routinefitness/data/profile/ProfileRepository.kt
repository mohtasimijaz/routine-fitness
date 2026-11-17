package io.github.mohtasimijaz.routinefitness.data.profile

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Keeps the user's setup answers on the phone, so they survive restarts.
 * [profile] is null until setup has been finished once.
 */
class ProfileRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(prefs.readProfile())
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    fun save(profile: UserProfile) {
        prefs.edit {
            putInt(KEY_VERSION, CURRENT_VERSION)
            putString(KEY_NAME, profile.name)
            putString(KEY_SEX, profile.sex.key)
            putInt(KEY_AGE, profile.ageYears)
            putFloat(KEY_HEIGHT_CM, profile.heightCm.toFloat())
            putFloat(KEY_WEIGHT_KG, profile.weightKg.toFloat())
            putString(KEY_HEIGHT_UNIT, profile.heightUnit.key)
            putString(KEY_WEIGHT_UNIT, profile.weightUnit.key)
            putString(KEY_GOAL, profile.goal.key)
            putString(KEY_LEVEL, profile.level.key)
            putString(KEY_PLACE, profile.place.key)
            putStringSet(KEY_EQUIPMENT, profile.equipment.map { it.key }.toSet())
            putStringSet(KEY_TRAINING_DAYS, profile.trainingDays.map { it.value.toString() }.toSet())
            putString(KEY_DIET_TYPE, profile.dietType.key)
            putString(KEY_FOOD_STYLE, profile.foodStyle.key)
            putInt(KEY_PLAN_WEEKS, profile.planWeeks)
            putInt(KEY_REMINDER_MINUTE, profile.reminderTime?.let { it.hour * 60 + it.minute } ?: NO_REMINDER)
            putLong(KEY_START_EPOCH_DAY, profile.startDate.toEpochDay())
            putBoolean(KEY_PLAN_ACTIVE, profile.planActive)
            putInt(KEY_KCAL_ADJUSTMENT, profile.calorieAdjustmentKcal)
            val checkFrom = profile.calorieCheckFrom
            if (checkFrom == null) remove(KEY_KCAL_CHECK_FROM) else putLong(KEY_KCAL_CHECK_FROM, checkFrom.toEpochDay())
            putLong(KEY_PLAN_CREATED_AT, profile.planCreatedAtMillis)
            putBoolean(KEY_BUILD_AT_MAINTENANCE, profile.buildMuscleAtMaintenance)
        }
        _profile.value = profile
    }

    /** "Delete plan": keeps name, body details and preferences, but ends the plan. */
    fun endPlan() {
        _profile.value?.let { save(it.copy(planActive = false)) }
    }

    private companion object {
        const val PREFS_NAME = "routine_fitness_profile"
        const val CURRENT_VERSION = 1
        const val NO_REMINDER = -1

        const val KEY_VERSION = "version"
        const val KEY_NAME = "name"
        const val KEY_SEX = "sex"
        const val KEY_AGE = "age_years"
        const val KEY_HEIGHT_CM = "height_cm"
        const val KEY_WEIGHT_KG = "weight_kg"
        const val KEY_HEIGHT_UNIT = "height_unit"
        const val KEY_WEIGHT_UNIT = "weight_unit"
        const val KEY_GOAL = "goal"
        const val KEY_LEVEL = "level"
        const val KEY_PLACE = "place"
        const val KEY_EQUIPMENT = "equipment"
        const val KEY_TRAINING_DAYS = "training_days"
        const val KEY_DIET_TYPE = "diet_type"
        const val KEY_FOOD_STYLE = "food_style"
        const val KEY_PLAN_WEEKS = "plan_weeks"
        const val KEY_REMINDER_MINUTE = "reminder_minute_of_day"
        const val KEY_START_EPOCH_DAY = "start_epoch_day"
        const val KEY_PLAN_ACTIVE = "plan_active"
        const val KEY_KCAL_ADJUSTMENT = "kcal_adjustment"
        const val KEY_KCAL_CHECK_FROM = "kcal_check_from_epoch_day"
        const val KEY_PLAN_CREATED_AT = "plan_created_at_millis"
        const val KEY_BUILD_AT_MAINTENANCE = "build_muscle_at_maintenance"

        /** Returns null if setup was never finished or anything stored is unreadable. */
        fun SharedPreferences.readProfile(): UserProfile? {
            if (getInt(KEY_VERSION, 0) != CURRENT_VERSION) return null
            val reminderMinute = getInt(KEY_REMINDER_MINUTE, NO_REMINDER)
            return UserProfile(
                name = getString(KEY_NAME, null).orEmpty(),
                sex = choiceFromKey<Sex>(getString(KEY_SEX, null)) ?: return null,
                ageYears = getInt(KEY_AGE, 0).takeIf { it in ProfileLimits.AGE_YEARS } ?: return null,
                heightCm = getFloat(KEY_HEIGHT_CM, 0f).toDouble().takeIf { it > 0 } ?: return null,
                weightKg = getFloat(KEY_WEIGHT_KG, 0f).toDouble().takeIf { it > 0 } ?: return null,
                heightUnit = choiceFromKey<HeightUnit>(getString(KEY_HEIGHT_UNIT, null)) ?: HeightUnit.Cm,
                weightUnit = choiceFromKey<WeightUnit>(getString(KEY_WEIGHT_UNIT, null)) ?: WeightUnit.Kg,
                goal = choiceFromKey<Goal>(getString(KEY_GOAL, null)) ?: return null,
                level = choiceFromKey<Level>(getString(KEY_LEVEL, null)) ?: return null,
                place = choiceFromKey<TrainingPlace>(getString(KEY_PLACE, null)) ?: return null,
                equipment = getStringSet(KEY_EQUIPMENT, null).orEmpty()
                    .mapNotNull { choiceFromKey<Equipment>(it) }.toSet(),
                trainingDays = getStringSet(KEY_TRAINING_DAYS, null).orEmpty()
                    .mapNotNull { it.toIntOrNull()?.takeIf { day -> day in 1..7 }?.let(DayOfWeek::of) }
                    .toSet()
                    .takeIf { it.size in ProfileLimits.TRAINING_DAYS } ?: return null,
                dietType = choiceFromKey<DietType>(getString(KEY_DIET_TYPE, null)) ?: return null,
                foodStyle = choiceFromKey<FoodStyle>(getString(KEY_FOOD_STYLE, null)) ?: return null,
                planWeeks = getInt(KEY_PLAN_WEEKS, 0).takeIf { it in ProfileLimits.PLAN_WEEKS } ?: return null,
                reminderTime = reminderMinute.takeIf { it in 0 until 24 * 60 }
                    ?.let { LocalTime.of(it / 60, it % 60) },
                startDate = if (contains(KEY_START_EPOCH_DAY)) {
                    LocalDate.ofEpochDay(getLong(KEY_START_EPOCH_DAY, 0))
                } else {
                    return null
                },
                planActive = getBoolean(KEY_PLAN_ACTIVE, true),
                calorieAdjustmentKcal = getInt(KEY_KCAL_ADJUSTMENT, 0),
                calorieCheckFrom = if (contains(KEY_KCAL_CHECK_FROM)) LocalDate.ofEpochDay(getLong(KEY_KCAL_CHECK_FROM, 0)) else null,
                planCreatedAtMillis = getLong(KEY_PLAN_CREATED_AT, 0),
                buildMuscleAtMaintenance = getBoolean(KEY_BUILD_AT_MAINTENANCE, false),
            )
        }
    }
}
