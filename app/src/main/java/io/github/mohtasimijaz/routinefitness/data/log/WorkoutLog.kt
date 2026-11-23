package io.github.mohtasimijaz.routinefitness.data.log

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * One workout the user started, for one day of the plan.
 * [finishedAtMillis] is null while it is still in progress.
 */
@Entity(tableName = "workout_sessions", indices = [Index(value = ["epochDay"])])
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** The plan day this workout belongs to (LocalDate.toEpochDay()). */
    val epochDay: Long,
    /** DayType name, e.g. "FullBodyA" (kept for history if the plan changes later). */
    val dayType: String,
    val startedAtMillis: Long,
    val finishedAtMillis: Long? = null,
    /** Set while the workout is paused; the time away is not counted (see ActiveWorkout.pause). */
    val pausedAtMillis: Long? = null,
)

/** One finished set (or one finished warm-up, finisher or stretch item). */
@Entity(
    tableName = "set_logs",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId"]), Index(value = ["exerciseId"])],
)
data class SetLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    /** Position of the item in the workout (warm-up, main, finisher, stretch in order). */
    val itemIndex: Int,
    val exerciseId: String,
    /** 1-based. */
    val setNumber: Int,
    /** Reps, seconds or minutes actually done, depending on the exercise. */
    val amount: Int,
    /** Weight used, in kg; null for bodyweight exercises. */
    val weightKg: Double? = null,
    val completedAtMillis: Long,
)

@Dao
interface WorkoutLogDao {

    @Insert
    suspend fun insertSession(session: WorkoutSession): Long

    @Query("UPDATE workout_sessions SET finishedAtMillis = :finishedAt WHERE id = :sessionId")
    suspend fun finishSession(sessionId: Long, finishedAt: Long)

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("UPDATE workout_sessions SET pausedAtMillis = :pausedAt WHERE id = :sessionId")
    suspend fun setPaused(sessionId: Long, pausedAt: Long?)

    /** Moves the start later by the time spent paused, so it doesn't count as training time. */
    @Query("UPDATE workout_sessions SET startedAtMillis = startedAtMillis + :ms WHERE id = :sessionId")
    suspend fun shiftStart(sessionId: Long, ms: Long)

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId")
    suspend fun session(sessionId: Long): WorkoutSession?

    /** The latest workout started for a plan day, finished or not. */
    @Query("SELECT * FROM workout_sessions WHERE epochDay = :epochDay ORDER BY startedAtMillis DESC LIMIT 1")
    suspend fun latestSessionForDay(epochDay: Long): WorkoutSession?

    @Query("SELECT * FROM workout_sessions ORDER BY startedAtMillis DESC")
    fun observeSessions(): Flow<List<WorkoutSession>>

    /** Deletes every workout; their sets go with them (foreign key cascade). */
    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAll()

    @Insert
    suspend fun insertSet(set: SetLog): Long

    @Query("SELECT * FROM set_logs WHERE sessionId = :sessionId ORDER BY itemIndex, setNumber")
    suspend fun setsForSession(sessionId: Long): List<SetLog>

    /** Live list of the sets done so far, for the workout ring on Today. */
    @Query("SELECT * FROM set_logs WHERE sessionId = :sessionId")
    fun observeSetsForSession(sessionId: Long): Flow<List<SetLog>>

    @Query("SELECT COUNT(*) FROM set_logs WHERE sessionId = :sessionId")
    suspend fun setCount(sessionId: Long): Int

    /** Weight used the last time this exercise was done, for the suggestion next time. */
    @Query(
        "SELECT weightKg FROM set_logs WHERE exerciseId = :exerciseId AND weightKg IS NOT NULL " +
            "ORDER BY completedAtMillis DESC LIMIT 1",
    )
    suspend fun lastWeightKg(exerciseId: String): Double?
}

@Database(
    entities = [WorkoutSession::class, SetLog::class, MealSwap::class, WeightEntry::class, DailyCheck::class],
    version = 5,
    exportSchema = true,
    // Version 2 adds meal swaps, version 3 the weight log, version 4 the pause time of a workout,
    // version 5 the walk and meal ticks. Each only adds; Room copies everything else across.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun workoutLogDao(): WorkoutLogDao

    abstract fun mealSwapDao(): MealSwapDao

    abstract fun weightDao(): WeightDao

    abstract fun dailyCheckDao(): DailyCheckDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "routine_fitness.db")
                .build()
                .also { instance = it }
        }
    }
}

/**
 * The workouts that belong to the current plan: those started after it was made.
 * A new plan started on a day when the old plan's workout was already done (or half done)
 * then starts that day fresh. The full history is still kept for "Recent workouts".
 */
fun List<WorkoutSession>.forPlan(planCreatedAtMillis: Long): List<WorkoutSession> =
    filter { it.startedAtMillis >= planCreatedAtMillis }
