package io.github.mohtasimijaz.routinefitness.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import io.github.mohtasimijaz.routinefitness.data.profile.Sex
import io.github.mohtasimijaz.routinefitness.data.profile.TrainingPlace
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Text shown for each answer, in the current app language. */

@StringRes fun Sex.labelRes(): Int = when (this) {
    Sex.Male -> R.string.sex_male
    Sex.Female -> R.string.sex_female
}

@StringRes fun Goal.labelRes(): Int = when (this) {
    Goal.LoseWeight -> R.string.goal_lose_weight
    Goal.BuildMuscle -> R.string.goal_build_muscle
    Goal.StayFit -> R.string.goal_stay_fit
}

@StringRes fun Goal.descriptionRes(): Int = when (this) {
    Goal.LoseWeight -> R.string.goal_lose_weight_desc
    Goal.BuildMuscle -> R.string.goal_build_muscle_desc
    Goal.StayFit -> R.string.goal_stay_fit_desc
}

@StringRes fun Level.labelRes(): Int = when (this) {
    Level.Beginner -> R.string.level_beginner
    Level.Intermediate -> R.string.level_intermediate
    Level.Advanced -> R.string.level_advanced
}

@StringRes fun Level.descriptionRes(): Int = when (this) {
    Level.Beginner -> R.string.level_beginner_desc
    Level.Intermediate -> R.string.level_intermediate_desc
    Level.Advanced -> R.string.level_advanced_desc
}

@StringRes fun TrainingPlace.labelRes(): Int = when (this) {
    TrainingPlace.Home -> R.string.place_home
    TrainingPlace.Gym -> R.string.place_gym
    TrainingPlace.Both -> R.string.place_both
}

@StringRes fun TrainingPlace.descriptionRes(): Int = when (this) {
    TrainingPlace.Home -> R.string.place_home_desc
    TrainingPlace.Gym -> R.string.place_gym_desc
    TrainingPlace.Both -> R.string.place_both_desc
}

@StringRes fun Equipment.labelRes(): Int = when (this) {
    Equipment.Dumbbells -> R.string.equipment_dumbbells
    Equipment.ResistanceBand -> R.string.equipment_band
    Equipment.PullUpBar -> R.string.equipment_pull_up_bar
}

@StringRes fun DietType.labelRes(): Int = when (this) {
    DietType.Veg -> R.string.diet_veg
    DietType.VegEggs -> R.string.diet_veg_eggs
    DietType.NonVeg -> R.string.diet_non_veg
}

@StringRes fun DietType.descriptionRes(): Int = when (this) {
    DietType.Veg -> R.string.diet_veg_desc
    DietType.VegEggs -> R.string.diet_veg_eggs_desc
    DietType.NonVeg -> R.string.diet_non_veg_desc
}

@StringRes fun FoodStyle.labelRes(): Int = when (this) {
    FoodStyle.Pakistani -> R.string.food_pakistani
    FoodStyle.International -> R.string.food_international
    FoodStyle.Mixed -> R.string.food_mixed
}

@StringRes fun FoodStyle.descriptionRes(): Int = when (this) {
    FoodStyle.Pakistani -> R.string.food_pakistani_desc
    FoodStyle.International -> R.string.food_international_desc
    FoodStyle.Mixed -> R.string.food_mixed_desc
}

/** The locale the app is currently showing (English or Urdu). */
@Composable
@ReadOnlyComposable
fun currentLocale(): Locale =
    ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()

/** Urdu lists use the Arabic comma "،". */
fun Locale.listSeparator(): String = if (language == "ur") "، " else ", "

fun DayOfWeek.fullName(locale: Locale): String =
    getDisplayName(java.time.format.TextStyle.FULL, locale)

fun DayOfWeek.shortName(locale: Locale): String =
    getDisplayName(java.time.format.TextStyle.SHORT, locale)

/** "Sun, 7 Feb 2027" in English, "اتوار، 7 فروری 2027" in Urdu. */
fun LocalDate.planDate(locale: Locale): String {
    val pattern = if (locale.language == "ur") "EEEE، d MMMM yyyy" else "EEE, d MMM yyyy"
    return format(DateTimeFormatter.ofPattern(pattern, locale))
}
