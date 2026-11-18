package io.github.mohtasimijaz.routinefitness.domain.plan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The release build (R8) shortens class and enum names and renumbers resources, so anything
 * saved on the phone must use fixed keys, never `name`, `valueOf` or `toString()`.
 */
class StoredKeysTest {

    @Test
    fun day_type_keys_are_unique_and_match_what_older_versions_saved() {
        assertEquals(DayType.entries.size, DayType.entries.map { it.key }.toSet().size)
        // Older test versions saved `name`; here (not shortened) name == key, so those rows still match.
        DayType.entries.forEach { assertEquals(it.name, it.key) }
        DayType.entries.forEach { assertEquals(it, DayType.fromKey(it.key)) }
        assertNull(DayType.fromKey("a"))
        assertNull(DayType.fromKey(null))
    }

    @Test
    fun meal_list_fingerprint_uses_only_stable_values() {
        val text = PlanGenerator.mealListFingerprint()
        assertFalse("must not contain toString() output", text.contains("Meal("))
        // Every part is an id like "b12" or a number: no enum names, no resource ids.
        val parts = text.split("|", ",")
        assertTrue(parts.all { it.matches(Regex("""[a-z]\d+|\d+""")) })
        assertEquals(PlanGenerator.mealListHash, text.hashCode())
    }

    @Test
    fun no_saved_data_uses_enum_names() {
        val main = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val offenders = main.walk().filter { it.extension == "kt" }.flatMap { file ->
            file.readLines().mapIndexedNotNull { i, line ->
                val code = line.substringBefore("//")
                val bad = Regex("""\b\w+Type\.name\b|\.valueOf\(|enumValueOf""").containsMatchIn(code) ||
                    code.contains("MealLibrary.all.joinToString(\"|\")") && !code.contains("{")
                if (bad) "${file.name}:${i + 1}  ${line.trim()}" else null
            }
        }.toList()
        assertTrue("Save a fixed key instead:\n" + offenders.joinToString("\n"), offenders.isEmpty())
    }
}
