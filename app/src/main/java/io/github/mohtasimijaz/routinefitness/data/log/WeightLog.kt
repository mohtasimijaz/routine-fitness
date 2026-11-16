package io.github.mohtasimijaz.routinefitness.data.log

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** The user's weight on one day (one entry per day; logging again replaces it). */
@Entity(tableName = "weight_entries")
data class WeightEntry(
    @PrimaryKey val epochDay: Long,
    val weightKg: Double,
)

@Dao
interface WeightDao {

    @Query("SELECT * FROM weight_entries ORDER BY epochDay")
    fun observeAll(): Flow<List<WeightEntry>>

    @Upsert
    suspend fun save(entry: WeightEntry)

    @Query("DELETE FROM weight_entries WHERE epochDay = :epochDay")
    suspend fun remove(epochDay: Long)

    @Query("DELETE FROM weight_entries")
    suspend fun deleteAll()
}
