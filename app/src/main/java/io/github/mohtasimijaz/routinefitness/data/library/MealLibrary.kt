package io.github.mohtasimijaz.routinefitness.data.library

import io.github.mohtasimijaz.routinefitness.R

/**
 * The 87 approved meals (notes/fitness-content-v1.md, Part 2), one standard portion each.
 * Generated from that file; names are in res/values/strings_meals.xml and values-ur.
 * Never change a [Meal.id]: saved plans will refer to it.
 */
object MealLibrary {

    val all: List<Meal> = listOf(
        Meal("b1", R.string.meal_b1, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Veg, kcal = 390, proteinG = 14, carbsG = 52, fatG = 14), // Vegetable paratha (light) & yogurt
        Meal("b2", R.string.meal_b2, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Veg, kcal = 390, proteinG = 16, carbsG = 58, fatG = 10), // Chanay with whole-wheat roti
        Meal("b3", R.string.meal_b3, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Veg, kcal = 370, proteinG = 15, carbsG = 55, fatG = 10), // Daliya with milk & nuts
        Meal("b4", R.string.meal_b4, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Veg, kcal = 330, proteinG = 18, carbsG = 38, fatG = 12), // Besan chilla & mint chutney
        Meal("b5", R.string.meal_b5, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Veg, kcal = 395, proteinG = 24, carbsG = 34, fatG = 18), // Paneer bhurji & roti
        Meal("b6", R.string.meal_b6, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Veg, kcal = 375, proteinG = 14, carbsG = 60, fatG = 9), // Oats kheer with dates
        Meal("b7", R.string.meal_b7, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Egg, kcal = 420, proteinG = 22, carbsG = 44, fatG = 17), // Egg paratha (light) & yogurt
        Meal("b8", R.string.meal_b8, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Egg, kcal = 335, proteinG = 18, carbsG = 30, fatG = 16), // Desi masala omelette & roti
        Meal("b9", R.string.meal_b9, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Egg, kcal = 310, proteinG = 17, carbsG = 36, fatG = 11), // Boiled eggs, toast & chai (less sugar)
        Meal("b10", R.string.meal_b10, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Meat, kcal = 375, proteinG = 30, carbsG = 32, fatG = 14), // Chicken qeema & roti
        Meal("b11", R.string.meal_b11, MealSlot.Breakfast, Cuisine.Pakistani, MealKind.Meat, kcal = 355, proteinG = 28, carbsG = 34, fatG = 12), // Chicken shami kebab, roti & salad
        Meal("b12", R.string.meal_b12, MealSlot.Breakfast, Cuisine.International, MealKind.Veg, kcal = 430, proteinG = 16, carbsG = 62, fatG = 13), // Oats with milk, banana & peanut butter
        Meal("b13", R.string.meal_b13, MealSlot.Breakfast, Cuisine.International, MealKind.Veg, kcal = 360, proteinG = 22, carbsG = 48, fatG = 9), // Greek yogurt, berries & granola
        Meal("b14", R.string.meal_b14, MealSlot.Breakfast, Cuisine.International, MealKind.Veg, kcal = 390, proteinG = 14, carbsG = 52, fatG = 14), // Peanut butter & banana toast
        Meal("b15", R.string.meal_b15, MealSlot.Breakfast, Cuisine.International, MealKind.Veg, kcal = 390, proteinG = 15, carbsG = 64, fatG = 8), // Oat, banana & date smoothie
        Meal("b16", R.string.meal_b16, MealSlot.Breakfast, Cuisine.International, MealKind.Veg, kcal = 380, proteinG = 14, carbsG = 56, fatG = 11), // Overnight oats with chia & mango
        Meal("b17", R.string.meal_b17, MealSlot.Breakfast, Cuisine.International, MealKind.Veg, kcal = 375, proteinG = 18, carbsG = 40, fatG = 16), // Avocado toast & cottage cheese
        Meal("b18", R.string.meal_b18, MealSlot.Breakfast, Cuisine.International, MealKind.Egg, kcal = 345, proteinG = 20, carbsG = 30, fatG = 16), // Veggie scrambled eggs & toast
        Meal("b19", R.string.meal_b19, MealSlot.Breakfast, Cuisine.International, MealKind.Egg, kcal = 365, proteinG = 22, carbsG = 36, fatG = 15), // Egg & cheese wholegrain sandwich
        Meal("b20", R.string.meal_b20, MealSlot.Breakfast, Cuisine.International, MealKind.Egg, kcal = 305, proteinG = 19, carbsG = 24, fatG = 15), // Spinach omelette & fruit
        Meal("b21", R.string.meal_b21, MealSlot.Breakfast, Cuisine.International, MealKind.Meat, kcal = 365, proteinG = 28, carbsG = 38, fatG = 11), // Chicken & veggie breakfast wrap
        Meal("l1", R.string.meal_l1, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Veg, kcal = 480, proteinG = 20, carbsG = 78, fatG = 10), // Moong daal, rice & salad
        Meal("l2", R.string.meal_l2, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Veg, kcal = 495, proteinG = 22, carbsG = 70, fatG = 14), // Chana masala, roti & raita
        Meal("l3", R.string.meal_l3, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Veg, kcal = 485, proteinG = 18, carbsG = 72, fatG = 14), // Mix sabzi, 2 roti & yogurt
        Meal("l4", R.string.meal_l4, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Veg, kcal = 460, proteinG = 26, carbsG = 40, fatG = 22), // Palak paneer & roti
        Meal("l5", R.string.meal_l5, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Veg, kcal = 480, proteinG = 22, carbsG = 76, fatG = 10), // Lobia curry & rice
        Meal("l6", R.string.meal_l6, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Veg, kcal = 480, proteinG = 20, carbsG = 66, fatG = 15), // Bhindi, daal & roti
        Meal("l7", R.string.meal_l7, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Meat, kcal = 620, proteinG = 48, carbsG = 52, fatG = 24), // Chicken karahi (less oil), roti & salad
        Meal("l8", R.string.meal_l8, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Meat, kcal = 580, proteinG = 36, carbsG = 78, fatG = 14), // Chicken pulao & raita
        Meal("l9", R.string.meal_l9, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Meat, kcal = 505, proteinG = 38, carbsG = 48, fatG = 18), // Daal gosht (lean) & roti
        Meal("l10", R.string.meal_l10, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Meat, kcal = 470, proteinG = 46, carbsG = 40, fatG = 14), // Chicken tikka, roti & salad
        Meal("l11", R.string.meal_l11, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Meat, kcal = 510, proteinG = 36, carbsG = 60, fatG = 14), // Fish curry & rice
        Meal("l12", R.string.meal_l12, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Meat, kcal = 490, proteinG = 36, carbsG = 42, fatG = 20), // Qeema matar & roti
        Meal("l13", R.string.meal_l13, MealSlot.Lunch, Cuisine.Pakistani, MealKind.Meat, kcal = 480, proteinG = 34, carbsG = 54, fatG = 14), // Chicken haleem (light)
        Meal("l14", R.string.meal_l14, MealSlot.Lunch, Cuisine.International, MealKind.Veg, kcal = 455, proteinG = 20, carbsG = 62, fatG = 14), // Chickpea & quinoa salad
        Meal("l15", R.string.meal_l15, MealSlot.Lunch, Cuisine.International, MealKind.Veg, kcal = 525, proteinG = 22, carbsG = 78, fatG = 14), // Wholewheat veggie pasta
        Meal("l16", R.string.meal_l16, MealSlot.Lunch, Cuisine.International, MealKind.Veg, kcal = 515, proteinG = 22, carbsG = 80, fatG = 12), // Bean burrito bowl
        Meal("l17", R.string.meal_l17, MealSlot.Lunch, Cuisine.International, MealKind.Veg, kcal = 520, proteinG = 26, carbsG = 68, fatG = 16), // Paneer stir-fry & rice
        Meal("l18", R.string.meal_l18, MealSlot.Lunch, Cuisine.International, MealKind.Veg, kcal = 415, proteinG = 22, carbsG = 64, fatG = 8), // Lentil soup & wholegrain bread
        Meal("l19", R.string.meal_l19, MealSlot.Lunch, Cuisine.International, MealKind.Meat, kcal = 455, proteinG = 42, carbsG = 40, fatG = 14), // Grilled chicken salad & wrap
        Meal("l20", R.string.meal_l20, MealSlot.Lunch, Cuisine.International, MealKind.Meat, kcal = 550, proteinG = 44, carbsG = 66, fatG = 12), // Chicken, rice & veggie bowl
        Meal("l21", R.string.meal_l21, MealSlot.Lunch, Cuisine.International, MealKind.Meat, kcal = 420, proteinG = 34, carbsG = 44, fatG = 12), // Tuna sandwich & salad
        Meal("l22", R.string.meal_l22, MealSlot.Lunch, Cuisine.International, MealKind.Meat, kcal = 565, proteinG = 40, carbsG = 70, fatG = 14), // Wholewheat chicken pasta
        Meal("l23", R.string.meal_l23, MealSlot.Lunch, Cuisine.International, MealKind.Meat, kcal = 545, proteinG = 38, carbsG = 62, fatG = 16), // Lean beef stir-fry & rice
        Meal("l24", R.string.meal_l24, MealSlot.Lunch, Cuisine.International, MealKind.Meat, kcal = 530, proteinG = 40, carbsG = 56, fatG = 16), // Chicken shawarma bowl
        Meal("d1", R.string.meal_d1, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Veg, kcal = 575, proteinG = 26, carbsG = 86, fatG = 14), // Daal mash & brown rice
        Meal("d2", R.string.meal_d2, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Veg, kcal = 400, proteinG = 22, carbsG = 56, fatG = 10), // Mixed daal, roti & salad
        Meal("d3", R.string.meal_d3, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Veg, kcal = 415, proteinG = 14, carbsG = 58, fatG = 14), // Aloo gobi (light), roti & raita
        Meal("d4", R.string.meal_d4, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Veg, kcal = 450, proteinG = 18, carbsG = 72, fatG = 10), // Vegetable khichdi & yogurt
        Meal("d5", R.string.meal_d5, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Veg, kcal = 415, proteinG = 14, carbsG = 54, fatG = 16), // Saag & makki roti
        Meal("d6", R.string.meal_d6, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Veg, kcal = 435, proteinG = 28, carbsG = 36, fatG = 20), // Paneer tikka, salad & roti
        Meal("d7", R.string.meal_d7, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Meat, kcal = 485, proteinG = 42, carbsG = 34, fatG = 20), // Chicken handi (light) & roti
        Meal("d8", R.string.meal_d8, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Meat, kcal = 390, proteinG = 38, carbsG = 32, fatG = 12), // Grilled fish, salad & roti
        Meal("d9", R.string.meal_d9, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Meat, kcal = 520, proteinG = 40, carbsG = 58, fatG = 14), // Chicken jalfrezi & rice
        Meal("d10", R.string.meal_d10, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Meat, kcal = 425, proteinG = 36, carbsG = 34, fatG = 16), // Chicken seekh kebab, salad & roti
        Meal("d11", R.string.meal_d11, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Meat, kcal = 320, proteinG = 30, carbsG = 32, fatG = 8), // Chicken yakhni & roti
        Meal("d12", R.string.meal_d12, MealSlot.Dinner, Cuisine.Pakistani, MealKind.Meat, kcal = 460, proteinG = 36, carbsG = 34, fatG = 20), // Palak gosht (lean) & roti
        Meal("d13", R.string.meal_d13, MealSlot.Dinner, Cuisine.International, MealKind.Veg, kcal = 435, proteinG = 16, carbsG = 66, fatG = 12), // Wholewheat veggie noodles
        Meal("d14", R.string.meal_d14, MealSlot.Dinner, Cuisine.International, MealKind.Veg, kcal = 385, proteinG = 20, carbsG = 58, fatG = 8), // Lentil & vegetable soup with bread
        Meal("d15", R.string.meal_d15, MealSlot.Dinner, Cuisine.International, MealKind.Veg, kcal = 445, proteinG = 20, carbsG = 60, fatG = 14), // Stuffed bell peppers
        Meal("d16", R.string.meal_d16, MealSlot.Dinner, Cuisine.International, MealKind.Veg, kcal = 425, proteinG = 24, carbsG = 46, fatG = 16), // Paneer & veggie wrap
        Meal("d17", R.string.meal_d17, MealSlot.Dinner, Cuisine.International, MealKind.Veg, kcal = 465, proteinG = 20, carbsG = 56, fatG = 18), // Baked falafel & hummus bowl
        Meal("d18", R.string.meal_d18, MealSlot.Dinner, Cuisine.International, MealKind.Meat, kcal = 450, proteinG = 44, carbsG = 42, fatG = 12), // Baked chicken, potatoes & veg
        Meal("d19", R.string.meal_d19, MealSlot.Dinner, Cuisine.International, MealKind.Meat, kcal = 470, proteinG = 36, carbsG = 46, fatG = 16), // Grilled fish, rice & greens
        Meal("d20", R.string.meal_d20, MealSlot.Dinner, Cuisine.International, MealKind.Meat, kcal = 360, proteinG = 32, carbsG = 40, fatG = 8), // Chicken noodle soup
        Meal("d21", R.string.meal_d21, MealSlot.Dinner, Cuisine.International, MealKind.Meat, kcal = 455, proteinG = 38, carbsG = 44, fatG = 14), // Chicken fajita wrap
        Meal("d22", R.string.meal_d22, MealSlot.Dinner, Cuisine.International, MealKind.Egg, kcal = 430, proteinG = 18, carbsG = 62, fatG = 12), // Egg fried rice (light) & veg
        Meal("d23", R.string.meal_d23, MealSlot.Dinner, Cuisine.International, MealKind.Egg, kcal = 360, proteinG = 20, carbsG = 34, fatG = 16), // Shakshuka & bread
        Meal("s1", R.string.meal_s1, MealSlot.Snack, Cuisine.Pakistani, MealKind.Veg, kcal = 255, proteinG = 12, carbsG = 40, fatG = 5), // Chana chaat
        Meal("s2", R.string.meal_s2, MealSlot.Snack, Cuisine.Pakistani, MealKind.Veg, kcal = 180, proteinG = 3, carbsG = 40, fatG = 1), // Fruit chaat
        Meal("s3", R.string.meal_s3, MealSlot.Snack, Cuisine.Pakistani, MealKind.Veg, kcal = 190, proteinG = 10, carbsG = 28, fatG = 4), // Bhunay chanay (roasted chickpeas)
        Meal("s4", R.string.meal_s4, MealSlot.Snack, Cuisine.Pakistani, MealKind.Veg, kcal = 130, proteinG = 10, carbsG = 14, fatG = 4), // Namkeen lassi (low-fat)
        Meal("s5", R.string.meal_s5, MealSlot.Snack, Cuisine.Pakistani, MealKind.Veg, kcal = 210, proteinG = 9, carbsG = 12, fatG = 14), // Cucumber raita & a few nuts
        Meal("s6", R.string.meal_s6, MealSlot.Snack, Cuisine.Pakistani, MealKind.Veg, kcal = 260, proteinG = 9, carbsG = 38, fatG = 8), // Milk & dates
        Meal("s7", R.string.meal_s7, MealSlot.Snack, Cuisine.Pakistani, MealKind.Veg, kcal = 145, proteinG = 5, carbsG = 24, fatG = 3), // Roasted makhanay
        Meal("s8", R.string.meal_s8, MealSlot.Snack, Cuisine.Pakistani, MealKind.Veg, kcal = 160, proteinG = 5, carbsG = 30, fatG = 2), // Boiled corn (challi) with lemon
        Meal("s9", R.string.meal_s9, MealSlot.Snack, Cuisine.Pakistani, MealKind.Egg, kcal = 140, proteinG = 12, carbsG = 1, fatG = 10), // Boiled eggs with chaat masala
        Meal("s10", R.string.meal_s10, MealSlot.Snack, Cuisine.Pakistani, MealKind.Meat, kcal = 175, proteinG = 28, carbsG = 2, fatG = 6), // Chicken tikka bites
        Meal("s11", R.string.meal_s11, MealSlot.Snack, Cuisine.International, MealKind.Veg, kcal = 205, proteinG = 5, carbsG = 26, fatG = 9), // Apple & peanut butter
        Meal("s12", R.string.meal_s12, MealSlot.Snack, Cuisine.International, MealKind.Veg, kcal = 175, proteinG = 15, carbsG = 20, fatG = 4), // Greek yogurt & honey
        Meal("s13", R.string.meal_s13, MealSlot.Snack, Cuisine.International, MealKind.Veg, kcal = 185, proteinG = 6, carbsG = 6, fatG = 15), // Mixed nuts (30 g)
        Meal("s14", R.string.meal_s14, MealSlot.Snack, Cuisine.International, MealKind.Veg, kcal = 170, proteinG = 6, carbsG = 18, fatG = 8), // Hummus with carrot & cucumber
        Meal("s15", R.string.meal_s15, MealSlot.Snack, Cuisine.International, MealKind.Veg, kcal = 260, proteinG = 18, carbsG = 36, fatG = 5), // Milk & banana smoothie
        Meal("s16", R.string.meal_s16, MealSlot.Snack, Cuisine.International, MealKind.Veg, kcal = 180, proteinG = 14, carbsG = 18, fatG = 6), // Paneer & fruit
        Meal("s17", R.string.meal_s17, MealSlot.Snack, Cuisine.International, MealKind.Veg, kcal = 185, proteinG = 6, carbsG = 22, fatG = 8), // Rice cakes & peanut butter
        Meal("s18", R.string.meal_s18, MealSlot.Snack, Cuisine.International, MealKind.Meat, kcal = 170, proteinG = 18, carbsG = 16, fatG = 4), // Tuna on crackers
        Meal("s19", R.string.meal_s19, MealSlot.Snack, Cuisine.International, MealKind.Egg, kcal = 205, proteinG = 10, carbsG = 16, fatG = 11), // Egg & avocado toast (small)
    )

    private val byId: Map<String, Meal> = all.associateBy { it.id }

    fun byId(id: String): Meal? = byId[id]
}
