package io.github.mohtasimijaz.routinefitness.data.library

import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.DietType
import io.github.mohtasimijaz.routinefitness.data.profile.Equipment
import io.github.mohtasimijaz.routinefitness.data.profile.FoodStyle
import io.github.mohtasimijaz.routinefitness.data.profile.Level
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs

/** Checks that the built-in library matches the approved content list and is usable. */
class LibraryTest {

    private val exercises = ExerciseLibrary.all
    private val meals = MealLibrary.all

    // ------------------------------------------------------------ Sizes and keys

    @Test
    fun `library has all approved items`() {
        assertEquals(82, exercises.size)
        assertEquals((1..82).toList(), exercises.map { it.number })
        assertEquals(116, meals.size)
        assertEquals(29, meals.count { it.slot == MealSlot.Breakfast })
        assertEquals(30, meals.count { it.slot == MealSlot.Lunch })
        assertEquals(29, meals.count { it.slot == MealSlot.Dinner })
        assertEquals(28, meals.count { it.slot == MealSlot.Snack })
    }

    @Test
    fun `ids and names are unique`() {
        assertEquals(exercises.size, exercises.map { it.id }.toSet().size)
        assertEquals(exercises.size, exercises.map { it.nameRes }.toSet().size)
        assertEquals(meals.size, meals.map { it.id }.toSet().size)
        assertEquals(meals.size, meals.map { it.nameRes }.toSet().size)
        exercises.forEach { assertEquals(it, ExerciseLibrary.byId(it.id)) }
        meals.forEach { assertEquals(it, MealLibrary.byId(it.id)) }
    }

    // ------------------------------------------------------------ Names in both languages

    @Test
    fun `every exercise and meal has an English and an Urdu name`() {
        val english = readStrings("values/strings_exercises.xml") + readStrings("values/strings_meals.xml")
        val urdu = readStrings("values-ur/strings_exercises.xml") + readStrings("values-ur/strings_meals.xml")
        val idToKey = R.string::class.java.fields.associate { it.getInt(null) to it.name }
        val urduLetters = Regex("[\\u0600-\\u06FF]")

        (exercises.map { it.nameRes } + meals.map { it.nameRes }).forEach { res ->
            val key = checkNotNull(idToKey[res]) { "Unknown string id $res" }
            assertTrue("English name missing: $key", english[key].orEmpty().isNotBlank())
            assertTrue("Urdu name missing or not in Urdu: $key", urduLetters.containsMatchIn(urdu[key].orEmpty()))
        }
        assertEquals("Extra or missing Urdu names", english.keys, urdu.keys)
    }

    // ------------------------------------------------------------ Meals

    @Test
    fun `meal choices match the approved meal-count table`() {
        // Breakfast, lunch, dinner, snacks (notes/fitness-content-v1.md, "Meal counts per setup choice",
        // plus the 14 high-protein vegetarian meals added on 2026-11-17 and 15 more for the 1.8 g/kg
        // weight-loss protein target (10 Pakistani, 5 international), notes/nutrition/meal_data.py).
        val expected = mapOf(
            DietType.Veg to FoodStyle.Pakistani to listOf(11, 10, 10, 13),
            DietType.Veg to FoodStyle.International to listOf(9, 7, 7, 11),
            DietType.VegEggs to FoodStyle.Pakistani to listOf(14, 10, 10, 14),
            DietType.VegEggs to FoodStyle.International to listOf(12, 7, 9, 12),
            DietType.NonVeg to FoodStyle.Pakistani to listOf(16, 17, 16, 15),
            DietType.NonVeg to FoodStyle.International to listOf(13, 13, 13, 13),
        )
        expected.forEach { (choice, counts) ->
            val (diet, style) = choice
            val actual = MealSlot.entries.map { slot -> meals.count { it.slot == slot && it.fits(diet) && it.fits(style) } }
            assertEquals("$diet + $style", counts, actual)
        }
        // "Mix" uses every matching meal from both styles.
        DietType.entries.forEach { diet ->
            assertEquals(meals.count { it.fits(diet) }, meals.count { it.fits(diet) && it.fits(FoodStyle.Mixed) })
        }
    }

    @Test
    fun `diet filters never let in the wrong food`() {
        assertTrue(meals.filter { it.fits(DietType.Veg) }.all { it.kind == MealKind.Veg })
        assertTrue(meals.filter { it.fits(DietType.VegEggs) }.none { it.kind == MealKind.Meat })
    }

    @Test
    fun `calories agree with protein, carbs and fat`() {
        // Calories come from USDA data, which uses food-specific energy factors (fibre-rich fruit and
        // vegetables give fewer calories than the general 4-4-9 rule). So allow up to 15%; a typo
        // in the data would be far bigger than that.
        meals.forEach { meal ->
            val fromMacros = 4 * meal.proteinG + 4 * meal.carbsG + 9 * meal.fatG
            val difference = abs(fromMacros - meal.kcal).toDouble() / meal.kcal
            assertTrue("${meal.id}: ${meal.kcal} kcal vs $fromMacros from macros", difference <= 0.15)
        }
    }

    // ------------------------------------------------------------ Exercises

    @Test
    fun `every setup choice has enough exercises for a full workout`() {
        val equipmentChoices = Equipment.entries.powerSet()
        for (level in Level.entries) {
            val setups = equipmentChoices.map { Venue.Home to it } + (Venue.Gym to emptySet())
            for ((venue, owned) in setups) {
                val usable = exercises.filter { it.suits(level) && it.isAvailable(venue, owned) }
                fun count(movement: Movement) = usable.count { it.movement == movement }
                val where = "$level, $venue, $owned"
                assertTrue("Push: $where", count(Movement.Push) >= 2)
                assertTrue("Legs: $where", count(Movement.Legs) >= 3)
                assertTrue("Core: $where", count(Movement.Core) >= 3)
                assertTrue("Cardio: $where", count(Movement.Cardio) >= 2)
                assertTrue("Pull: $where", count(Movement.Pull) >= 2)
                assertTrue("Warm-up: $where", count(Movement.WarmUp) >= 4)
                assertTrue("Stretch: $where", count(Movement.Stretch) >= 5)
                assertTrue("Hamstrings: $where", usable.any { it.movement == Movement.Legs && Muscle.Hamstrings in it.muscles })
                // Fitter users always get some harder exercises, even at home with no equipment.
                if (level != Level.Beginner) {
                    assertTrue("Harder options: $where", usable.count { it.level != Level.Beginner } >= 6)
                }
            }
        }
    }

    @Test
    fun `equipment and level filters work`() {
        val bodyweightOnly = exercises.filter { it.isAvailable(Venue.Home, emptySet()) }
        assertTrue(bodyweightOnly.all { it.gear == Gear.None && Venue.Home in it.venues })
        assertTrue(exercises.filter { !it.isAvailable(Venue.Home, Equipment.entries.toSet()) }
            .none { it.gear == Gear.Dumbbells && Venue.Home in it.venues })
        assertTrue(exercises.filter { it.suits(Level.Beginner) }.all { it.level == Level.Beginner })
        assertEquals(exercises.size, exercises.count { it.suits(Level.Advanced) })
    }

    // ------------------------------------------------------------ Helpers

    private fun <T> List<T>.powerSet(): List<Set<T>> =
        fold(listOf(emptySet())) { subsets, item -> subsets + subsets.map { it + item } }

    /** Reads <string name="…">…</string> entries straight from the resource files. */
    private fun readStrings(path: String): Map<String, String> {
        val file = listOf("src/main/res/$path", "app/src/main/res/$path").map(::File).first { it.exists() }
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        return (0 until nodes.length).associate { i ->
            val node = nodes.item(i)
            node.attributes.getNamedItem("name").nodeValue to node.textContent
        }
    }
}
