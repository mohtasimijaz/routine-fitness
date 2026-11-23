package io.github.mohtasimijaz.routinefitness.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Version 5 (walk and meal ticks) may only ADD a table: every table people already have
 * (workouts, sets, meal swaps, weights) must stay exactly as it was, so the update keeps their data.
 */
class DatabaseSchemaTest {

    private val dir = listOf(File("schemas"), File("app/schemas")).first { it.isDirectory }
        .resolve("io.github.mohtasimijaz.routinefitness.data.log.AppDatabase")

    /** Table name → its CREATE TABLE statement, from Room's exported schema. */
    private fun tables(version: Int): Map<String, String> {
        val json = dir.resolve("$version.json").readText()
        val regex = Regex(""""tableName"\s*:\s*"([^"]+)"\s*,\s*"createSql"\s*:\s*"([^"]+)"""")
        return regex.findAll(json).associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun `version 5 keeps every older table unchanged and adds the ticks table`() {
        val v4 = tables(4)
        val v5 = tables(5)
        assertEquals(setOf("workout_sessions", "set_logs", "meal_swaps", "weight_entries"), v4.keys)
        v4.forEach { (name, sql) -> assertEquals("table $name changed", sql, v5[name]) }
        assertEquals(v4.keys + "daily_checks", v5.keys)
        assertTrue(v5.getValue("daily_checks").contains("PRIMARY KEY(`epochDay`, `kind`, `position`)"))
    }
}
