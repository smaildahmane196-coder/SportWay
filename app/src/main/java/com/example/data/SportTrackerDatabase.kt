package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Transaction
    @Query("SELECT * FROM workouts ORDER BY startedAtMillis DESC")
    fun observeAllWorkoutsWithPoints(): Flow<List<WorkoutWithPoints>>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :workoutId LIMIT 1")
    fun observeWorkoutById(workoutId: Long): Flow<WorkoutWithPoints?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutePoints(points: List<RoutePointEntity>)

    @Transaction
    suspend fun insertWorkoutWithPoints(
        workout: WorkoutEntity,
        points: List<RoutePointEntity>
    ): Long {
        val id = insertWorkout(workout)
        if (points.isNotEmpty()) {
            insertRoutePoints(points.map { it.copy(id = 0L, workoutId = id) })
        }
        return id
    }

    @Query("UPDATE workouts SET title = :title, notes = :notes WHERE id = :id")
    suspend fun updateWorkoutMeta(id: Long, title: String, notes: String)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkoutById(id: Long)
}

@Database(
    entities = [WorkoutEntity::class, RoutePointEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SportTrackerDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: SportTrackerDatabase? = null

        fun getInstance(context: Context): SportTrackerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SportTrackerDatabase::class.java,
                    "sport_tracker.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
