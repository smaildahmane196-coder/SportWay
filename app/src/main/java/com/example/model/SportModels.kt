package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.SportCycling
import com.example.ui.theme.SportHiit
import com.example.ui.theme.SportHiking
import com.example.ui.theme.SportRunning
import com.example.ui.theme.SportWalking

enum class SportType(
    val id: String,
    val met: Double,
    val color: Color,
    val icon: ImageVector,
    val usesDistance: Boolean = true
) {
    RUNNING("running", 9.8, SportRunning, Icons.AutoMirrored.Filled.DirectionsRun, true),
    WALKING("walking", 3.8, SportWalking, Icons.AutoMirrored.Filled.DirectionsWalk, true),
    CYCLING("cycling", 7.5, SportCycling, Icons.Filled.DirectionsBike, true),
    HIKING("hiking", 6.0, SportHiking, Icons.Filled.Terrain, true),
    HIIT("hiit", 8.0, SportHiit, Icons.Filled.FitnessCenter, false);

    companion object {
        fun fromId(id: String): SportType = entries.firstOrNull { it.id == id } ?: RUNNING
    }
}

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    AR("ar", true),
    EN("en", false);

    fun toggled(): AppLanguage = if (this == AR) EN else AR
}

enum class DistanceUnit(val code: String, val metersPerUnit: Double) {
    KM("km", 1000.0),
    MI("mi", 1609.344);

    fun toggled(): DistanceUnit = if (this == KM) MI else KM
}

enum class AppTab(val route: String) {
    HOME("home"),
    TRACK("track"),
    HISTORY("history"),
    GOALS("goals")
}

enum class TrackingStatus {
    IDLE,
    TRACKING,
    PAUSED
}

enum class GpsSignalState {
    NO_PERMISSION,
    SEARCHING,
    GOOD,
    WEAK,
    DISABLED
}

data class LatLngPoint(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0,
    val timestampMillis: Long = 0L,
    val speedMps: Float = 0f
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.AR,
    val unit: DistanceUnit = DistanceUnit.KM,
    val weeklyDistanceGoalKm: Float = 25f,
    val weeklyWorkoutsGoal: Int = 4,
    val dailyCalorieGoal: Int = 450,
    val bodyWeightKg: Float = 72f,
    val darkMode: Boolean = false
)

data class LiveTrackingState(
    val status: TrackingStatus = TrackingStatus.IDLE,
    val sportType: SportType = SportType.RUNNING,
    val elapsedSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val currentSpeedMps: Float = 0f,
    val maxSpeedMps: Float = 0f,
    val elevationGainMeters: Double = 0.0,
    val calories: Int = 0,
    val routePoints: List<LatLngPoint> = emptyList(),
    val currentLocation: LatLngPoint? = null,
    val accuracyMeters: Float? = null,
    val gpsSignalState: GpsSignalState = GpsSignalState.SEARCHING,
    val hasLocationPermission: Boolean = false,
    val startedAtMillis: Long = 0L
) {
    val avgSpeedMps: Float
        get() = if (elapsedSeconds > 0 && distanceMeters > 0) (distanceMeters / elapsedSeconds).toFloat() else 0f

    val avgPaceSecondsPerKm: Int
        get() = if (distanceMeters >= 50.0 && elapsedSeconds > 0) {
            ((elapsedSeconds / (distanceMeters / 1000.0)).toInt()).coerceIn(60, 3600)
        } else 0
}

data class DailyActivity(
    val dayIndex: Int, // 0 = Mon ... 6 = Sun
    val distanceKm: Float,
    val durationMinutes: Int,
    val calories: Int,
    val isToday: Boolean
)

data class PersonalRecords(
    val longestDistanceMeters: Double = 0.0,
    val fastestPaceSecondsPerKm: Int = 0,
    val longestDurationSeconds: Long = 0L,
    val maxCalories: Int = 0
)

data class SummaryStats(
    val totalWorkouts: Int = 0,
    val totalDistanceMeters: Double = 0.0,
    val totalDurationSeconds: Long = 0L,
    val totalCalories: Int = 0,
    val weeklyDistanceMeters: Double = 0.0,
    val weeklyWorkoutsCount: Int = 0,
    val todayCalories: Int = 0,
    val streakDays: Int = 0
)
