package io.github.mohtasimijaz.routinefitness.data.log

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** A meal the user swapped: on plan day [epochDay], the meal at [position] is replaced. */
@Entity(tableName = "meal_swaps", primaryKeys = ["epochDay", "position"])
data class MealSwap(
    val epochDay: Long,
    /** Position of the meal in that day's list (0 = breakfast). */
    val position: Int,
    val mealId: String,
    /** Portion in quarters (4 = one standard portion). */
    val quarters: Int,
)

@Dao
interface MealSwapDao {

    @Query("SELECT * FROM meal_swaps")
    fun observeSwaps(): Flow<List<MealSwap>>

    @Upsert
    suspend fun save(swap: MealSwap)

    @Query("DELETE FROM meal_swaps WHERE epochDay = :epochDay AND position = :position")
    suspend fun remove(epochDay: Long, position: Int)

    /** Swaps belong to one plan; a new plan starts clean. */
    @Query("DELETE FROM meal_swaps")
    suspend fun clear()
}
