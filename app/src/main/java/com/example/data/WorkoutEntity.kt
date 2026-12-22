package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val sportType: String,
    val startedAtMillis: Long,
    val durationSeconds: Long,
    val distanceMeters: Double,
    val calories: Int,
    val avgPaceSecondsPerKm: Int,
    val maxSpeedMps: Float,
    val elevationGainMeters: Double,
    val notes: String = "",
    val isManual: Boolean = false
)

@Entity(
    tableName = "route_points",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["workoutId"])]
)
data class RoutePointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workoutId: Long,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double,
    val timestampMillis: Long,
    val speedMps: Float,
    val sequenceIndex: Int
)

data class WorkoutWithPoints(
    @Embedded val workout: WorkoutEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "workoutId"
    )
    val points: List<RoutePointEntity>
) {
    val sortedPoints: List<RoutePointEntity>
        get() = points.sortedBy { it.sequenceIndex }
}
