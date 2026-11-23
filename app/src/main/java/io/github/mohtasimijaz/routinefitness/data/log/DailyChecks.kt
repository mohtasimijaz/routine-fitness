package io.github.mohtasimijaz.routinefitness.data.log

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Something the user ticked off on plan day [epochDay]: the daily walk, or one meal.
 * A row means "done"; un-ticking deletes the row.
 */
@Entity(tableName = "daily_checks", primaryKeys = ["epochDay", "kind", "position"])
data class DailyCheck(
    val epochDay: Long,
    /** [KIND_WALK] or [KIND_MEAL]. Fixed text, never an enum name (see StoredKeysTest). */
    val kind: String,
    /** Meal position in that day's list (0 = breakfast); always 0 for the walk. */
    val position: Int = 0,
) {
    companion object {
        const val KIND_WALK = "walk"
        const val KIND_MEAL = "meal"
    }
}

@Dao
interface DailyCheckDao {

    @Query("SELECT * FROM daily_checks WHERE epochDay = :epochDay")
    fun observeDay(epochDay: Long): Flow<List<DailyCheck>>

    @Upsert
    suspend fun save(check: DailyCheck)

    @Query("DELETE FROM daily_checks WHERE epochDay = :epochDay AND kind = :kind AND position = :position")
    suspend fun remove(epochDay: Long, kind: String, position: Int)

    /** Ticks belong to one plan (meal positions change with a new plan), so a new plan starts clean. */
    @Query("DELETE FROM daily_checks")
    suspend fun clear()
}

/** What was ticked off on one day. */
data class DayChecks(val walkDone: Boolean, val mealsEaten: Set<Int>) {
    companion object {
        val None = DayChecks(walkDone = false, mealsEaten = emptySet())

        fun of(rows: List<DailyCheck>) = DayChecks(
            walkDone = rows.any { it.kind == DailyCheck.KIND_WALK },
            mealsEaten = rows.filter { it.kind == DailyCheck.KIND_MEAL }.map { it.position }.toSet(),
        )
    }
}
