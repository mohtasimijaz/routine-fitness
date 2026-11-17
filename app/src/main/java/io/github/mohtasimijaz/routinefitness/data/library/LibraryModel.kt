package io.github.mohtasimijaz.routinefitness.data.library

import androidx.annotation.StringRes
import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Level

// ================================================================ Exercises

/** Which part of a workout split an exercise belongs to. */
enum class Movement {
    /** Chest, shoulders, triceps. */
    Push,
    /** Back, biceps, rear shoulders, grip. */
    Pull,
    /** Thighs, hips, glutes, calves (squats, lunges, hinges). */
    Legs,
    Core,
    Cardio,
    WarmUp,
    Stretch,
}

/** Main muscles worked (shown on the exercise page later). */
enum class Muscle {
    Chest, Shoulders, Triceps, Back, LowerBack, Biceps, Forearms,
    Quads, Hamstrings, Glutes, Calves, Hips, Core, FullBody, HeartLungs,
}

/**
 * What an exercise needs. [homeEquipment] links it to the setup question
 * "What do you have at home?"; gear without a link can't be used at home.
 */
enum class Gear(val homeEquipment: Equipment?) {
    None(null),
    Dumbbells(Equipment.Dumbbells),
    ResistanceBand(Equipment.ResistanceBand),
    PullUpBar(Equipment.PullUpBar),
    Barbell(null),
    Machine(null),
    Cable(null),
    Treadmill(null),
    StationaryBike(null),
    SkippingRope(null),
}

enum class Venue { Home, Gym }

/** How the exercise is counted. */
enum class Measure { Reps, Seconds, Minutes }

data class Exercise(
    /** Stable key, saved in plans. Never change it. */
    val id: String,
    /** Number in the approved content list. */
    val number: Int,
    @param:StringRes val nameRes: Int,
    val movement: Movement,
    val muscles: Set<Muscle>,
    val gear: Gear,
    val venues: Set<Venue>,
    /** Lowest level the exercise suits; higher levels can do it too. */
    val level: Level,
    val measure: Measure,
    /** Done on the left and right side separately (count is per side). */
    val perSide: Boolean = false,
    /** Works several joints at once (squat, row); these go first in a workout. */
    val compound: Boolean = true,
) {
    /** Can this be done at [venue] with the user's home equipment? */
    fun isAvailable(venue: Venue, homeEquipment: Set<Equipment>): Boolean {
        if (venue !in venues) return false
        return when (venue) {
            Venue.Gym -> true
            Venue.Home -> gear == Gear.None || gear.homeEquipment in homeEquipment
        }
    }

    fun suits(userLevel: Level): Boolean = level <= userLevel

    /** Done with a weight, machine, cable or band, so the user chooses how heavy. */
    val usesLoad: Boolean
        get() = gear !in setOf(Gear.None, Gear.PullUpBar, Gear.Treadmill, Gear.StationaryBike, Gear.SkippingRope)
}

// ================================================================ Meals

enum class MealSlot { Breakfast, Lunch, Dinner, Snack }

enum class Cuisine { Pakistani, International }

/** 🟢 veg, 🥚 contains egg (no meat), 🔺 contains meat, chicken or fish. */
enum class MealKind { Veg, Egg, Meat }

data class Meal(
    /** Stable key ("b1", "l12"…), saved in plans. Never change it. */
    val id: String,
    @param:StringRes val nameRes: Int,
    val slot: MealSlot,
    val cuisine: Cuisine,
    val kind: MealKind,
    /** One standard portion. */
    val kcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
) {
    fun fits(diet: DietType): Boolean = when (diet) {
        DietType.Veg -> kind == MealKind.Veg
        DietType.VegEggs -> kind != MealKind.Meat
        DietType.NonVeg -> true
    }

    fun fits(style: FoodStyle): Boolean = when (style) {
        FoodStyle.Pakistani -> cuisine == Cuisine.Pakistani
        FoodStyle.International -> cuisine == Cuisine.International
        FoodStyle.Mixed -> true
    }
}
