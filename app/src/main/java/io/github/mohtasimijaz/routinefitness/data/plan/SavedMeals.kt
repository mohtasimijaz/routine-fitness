package io.github.mohtasimijaz.routinefitness.data.plan

import io.github.mohtasimijaz.routinefitness.data.library.MealLibrary
import io.github.mohtasimijaz.routinefitness.domain.plan.DayMeals
import io.github.mohtasimijaz.routinefitness.domain.plan.MealPortion
import java.io.File

/**
 * Keeps the plan's chosen meals in a small file, so the app doesn't have to choose them
 * again every time it opens. The file is only used when its key matches the current plan.
 *
 * Format: the key on the first line, then one line per day: "mealId*quarters,mealId*quarters,…".
 */
class SavedMeals(private val file: File) {

    /** The saved meal days for [key], or null if there are none (or they don't fit any more). */
    fun load(key: String): List<DayMeals>? = runCatching {
        if (!file.exists()) return null
        val lines = file.readLines()
        if (lines.firstOrNull() != key) return null
        lines.drop(1).map { line ->
            DayMeals(
                line.split(',').map { item ->
                    val (id, quarters) = item.split('*')
                    MealPortion(MealLibrary.byId(id) ?: return null, quarters.toInt())
                },
            )
        }
    }.getOrNull()

    fun save(key: String, days: List<DayMeals>) {
        runCatching {
            val text = buildString {
                appendLine(key)
                days.forEach { day -> appendLine(day.items.joinToString(",") { "${it.meal.id}*${it.quarters}" }) }
            }
            // Write to a temporary file first, so a half-written file is never read.
            val temp = File(file.parentFile, file.name + ".tmp")
            temp.writeText(text)
            if (!temp.renameTo(file)) {
                file.delete()
                temp.renameTo(file)
            }
        }
    }
}
