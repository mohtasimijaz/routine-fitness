package io.github.mohtasimijaz.routinefitness.ui.photos

import androidx.annotation.DrawableRes
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.Goal
import io.github.mohtasimijaz.routinefitness.domain.plan.DayType

/**
 * Which real photo belongs to an exercise, a meal, a workout day or a goal.
 * A photo is only listed where it truly shows that thing; everything else keeps the app's own
 * drawings (exercises) or meal-time colours (meals). Sources: PHOTO_CREDITS.md.
 */
object Photos {

    @DrawableRes
    fun exercise(id: String): Int? = EXERCISES[id]

    @DrawableRes
    fun meal(id: String): Int? = MEALS[id]

    @DrawableRes
    fun workoutDay(type: DayType): Int = when (type) {
        DayType.Push -> R.drawable.photo_wk_push
        DayType.Pull -> R.drawable.photo_wk_pull
        DayType.Upper -> R.drawable.photo_wk_upper
        DayType.Legs -> R.drawable.photo_ex_barbell_back_squat
        DayType.Lower -> R.drawable.photo_ex_barbell_deadlift
        DayType.FullBodyA, DayType.FullBodyB, DayType.FullBodyC -> R.drawable.photo_wk_full_body
    }

    @DrawableRes
    val restDay: Int = R.drawable.photo_wk_rest

    @DrawableRes
    fun goal(goal: Goal): Int = when (goal) {
        Goal.LoseWeight -> R.drawable.photo_goal_lose
        Goal.BuildMuscle -> R.drawable.photo_goal_build
        Goal.StayFit -> R.drawable.photo_goal_fit
    }

    internal val EXERCISES: Map<String, Int> = mapOf(
        "push_up" to R.drawable.photo_ex_push_up,
        "pull_up" to R.drawable.photo_ex_pull_up,
        "plank" to R.drawable.photo_ex_plank,
        "barbell_deadlift" to R.drawable.photo_ex_barbell_deadlift,
        "dumbbell_shoulder_press" to R.drawable.photo_ex_dumbbell_shoulder_press,
        "barbell_back_squat" to R.drawable.photo_ex_barbell_back_squat,
        "barbell_bench_press" to R.drawable.photo_ex_barbell_bench_press,
        "dumbbell_bench_press" to R.drawable.photo_ex_dumbbell_bench_press,
        "glute_bridge" to R.drawable.photo_ex_glute_bridge,
        "mountain_climber" to R.drawable.photo_ex_mountain_climber,
        "jumping_jacks" to R.drawable.photo_ex_jumping_jacks,
        "biceps_curl" to R.drawable.photo_ex_biceps_curl,
        "lat_pulldown" to R.drawable.photo_ex_lat_pulldown,
        "one_arm_dumbbell_row" to R.drawable.photo_ex_one_arm_dumbbell_row,
        "stationary_bike" to R.drawable.photo_ex_stationary_bike,
        "skipping_rope" to R.drawable.photo_ex_skipping_rope,
        "childs_pose" to R.drawable.photo_ex_childs_pose,
        "bodyweight_squat" to R.drawable.photo_ex_bodyweight_squat,
        "reverse_lunge" to R.drawable.photo_ex_reverse_lunge,
        "step_up" to R.drawable.photo_ex_step_up,
        "incline_treadmill_walk" to R.drawable.photo_ex_incline_treadmill_walk,
        "brisk_walk" to R.drawable.photo_ex_brisk_walk,
    )

    /** Meal id → photo of that dish (or the dish that is clearly the main part of it). */
    internal val MEALS: Map<String, Int> = mapOf(
        // Breakfast
        "b1" to R.drawable.photo_meal_paratha, // vegetable paratha & yogurt
        "b2" to R.drawable.photo_meal_chana_roti, // chanay with roti
        "b3" to R.drawable.photo_meal_oatmeal, // daliya (porridge) with milk & nuts
        "b6" to R.drawable.photo_meal_oatmeal, // oats kheer
        "b7" to R.drawable.photo_meal_paratha, // egg paratha
        "b8" to R.drawable.photo_meal_omelette, // desi masala omelette
        "b9" to R.drawable.photo_meal_boiled_eggs, // boiled eggs, toast & chai
        "b10" to R.drawable.photo_meal_keema, // chicken qeema
        "b12" to R.drawable.photo_meal_oatmeal, // oats with milk, banana & peanut butter
        "b13" to R.drawable.photo_meal_yogurt_granola, // Greek yogurt, berries & granola
        "b15" to R.drawable.photo_meal_banana_smoothie, // oat, banana & date smoothie
        "b16" to R.drawable.photo_meal_overnight_oats, // overnight oats
        "b17" to R.drawable.photo_meal_avocado_toast, // avocado toast
        "b18" to R.drawable.photo_meal_egg_cheese_toast, // scrambled eggs & toast
        "b19" to R.drawable.photo_meal_egg_cheese_toast, // egg & cheese sandwich
        "b20" to R.drawable.photo_meal_omelette, // spinach omelette
        "b21" to R.drawable.photo_meal_wrap, // chicken breakfast wrap
        "b22" to R.drawable.photo_meal_keema, // soya keema
        "b24" to R.drawable.photo_meal_yogurt_granola, // Greek yogurt bowl
        "b27" to R.drawable.photo_meal_oatmeal, // protein oats
        // Lunch
        "l1" to R.drawable.photo_meal_daal, // moong daal & rice
        "l2" to R.drawable.photo_meal_chana_masala, // chana masala
        "l4" to R.drawable.photo_meal_palak_paneer, // palak paneer
        "l7" to R.drawable.photo_meal_karahi, // chicken karahi
        "l8" to R.drawable.photo_meal_biryani, // chicken pulao
        "l10" to R.drawable.photo_meal_chicken_tikka, // chicken tikka
        "l11" to R.drawable.photo_meal_fish_curry, // fish curry & rice
        "l12" to R.drawable.photo_meal_keema, // qeema matar
        "l13" to R.drawable.photo_meal_haleem, // chicken haleem
        "l14" to R.drawable.photo_meal_quinoa_salad, // chickpea & quinoa salad
        "l15" to R.drawable.photo_meal_pasta, // veggie pasta
        "l16" to R.drawable.photo_meal_burrito_bowl, // bean burrito bowl
        "l18" to R.drawable.photo_meal_lentil_soup, // lentil soup & bread
        "l19" to R.drawable.photo_meal_chicken_salad, // grilled chicken salad
        "l21" to R.drawable.photo_meal_tuna_sandwich, // tuna sandwich
        "l22" to R.drawable.photo_meal_pasta, // chicken pasta
        "l24" to R.drawable.photo_meal_shawarma, // chicken shawarma bowl
        "l26" to R.drawable.photo_meal_rajma, // rajma, rice & raita
        "l27" to R.drawable.photo_meal_tofu_stir_fry, // tofu stir-fry
        "l28" to R.drawable.photo_meal_keema, // soya keema matar
        "l30" to R.drawable.photo_meal_veg_pulao, // soya chunk pulao
        // Dinner
        "d1" to R.drawable.photo_meal_daal, // daal mash & rice
        "d2" to R.drawable.photo_meal_daal, // mixed daal & roti
        "d4" to R.drawable.photo_meal_khichdi, // vegetable khichdi
        "d6" to R.drawable.photo_meal_paneer_tikka, // paneer tikka
        "d7" to R.drawable.photo_meal_chicken_curry, // chicken handi
        "d8" to R.drawable.photo_meal_grilled_fish, // grilled fish & roti
        "d9" to R.drawable.photo_meal_chicken_curry, // chicken jalfrezi
        "d10" to R.drawable.photo_meal_seekh_kebab, // seekh kebab
        "d13" to R.drawable.photo_meal_noodles, // veggie noodles
        "d14" to R.drawable.photo_meal_lentil_soup, // lentil & vegetable soup
        "d16" to R.drawable.photo_meal_wrap, // paneer & veggie wrap
        "d17" to R.drawable.photo_meal_falafel, // falafel & hummus bowl
        "d19" to R.drawable.photo_meal_grilled_fish, // grilled fish & rice
        "d21" to R.drawable.photo_meal_wrap, // chicken fajita wrap
        "d23" to R.drawable.photo_meal_shakshuka, // shakshuka
        "d24" to R.drawable.photo_meal_paneer_tikka, // soya & paneer tikka
        "d25" to R.drawable.photo_meal_daal, // daal with paneer
        // Snacks
        "s2" to R.drawable.photo_meal_fruit_salad, // fruit chaat
        "s3" to R.drawable.photo_meal_roasted_chickpeas, // bhunay chanay
        "s4" to R.drawable.photo_meal_lassi, // namkeen lassi
        "s5" to R.drawable.photo_meal_raita, // cucumber raita
        "s6" to R.drawable.photo_meal_dates_milk, // milk & dates
        "s8" to R.drawable.photo_meal_corn, // boiled corn
        "s9" to R.drawable.photo_meal_boiled_eggs, // boiled eggs
        "s10" to R.drawable.photo_meal_chicken_tikka, // chicken tikka bites
        "s11" to R.drawable.photo_meal_apple_peanut_butter, // apple & peanut butter
        "s13" to R.drawable.photo_meal_mixed_nuts, // mixed nuts
        "s14" to R.drawable.photo_meal_hummus, // hummus with carrot & cucumber
        "s15" to R.drawable.photo_meal_banana_smoothie, // milk & banana smoothie
        "s19" to R.drawable.photo_meal_avocado_toast, // egg & avocado toast
        "s21" to R.drawable.photo_meal_lassi, // thick lassi
        "s22" to R.drawable.photo_meal_edamame, // edamame
        "s25" to R.drawable.photo_meal_banana_smoothie, // whey & banana shake
        "s28" to R.drawable.photo_meal_lassi, // namkeen lassi
    )
}
