package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AppLanguage
import com.example.model.DistanceUnit
import com.example.model.LatLngPoint
import com.example.model.SportType
import com.example.model.UserPreferences
import com.example.util.SportFormatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SportTrackerRepository(
    private val workoutDao: WorkoutDao,
    context: Context
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    val workoutsWithPoints: Flow<List<WorkoutWithPoints>> =
        workoutDao.observeAllWorkoutsWithPoints()

    suspend fun saveWorkout(
        title: String,
        sportType: SportType,
        startedAtMillis: Long,
        durationSeconds: Long,
        distanceMeters: Double,
        elevationGainMeters: Double,
        maxSpeedMps: Float,
        notes: String,
        isManual: Boolean,
        points: List<LatLngPoint>
    ): Long {
        val weightKg = _preferences.value.bodyWeightKg
        val calories = SportFormatters.calculateCalories(
            sportType = sportType,
            durationSeconds = durationSeconds,
            weightKg = weightKg,
            distanceMeters = distanceMeters
        )
        val avgPace = if (distanceMeters >= 50.0 && durationSeconds > 0L) {
            ((durationSeconds / (distanceMeters / 1000.0)).toInt()).coerceIn(60, 3600)
        } else 0

        val entity = WorkoutEntity(
            title = title.trim(),
            sportType = sportType.id,
            startedAtMillis = startedAtMillis,
            durationSeconds = durationSeconds,
            distanceMeters = distanceMeters,
            calories = calories,
            avgPaceSecondsPerKm = avgPace,
            maxSpeedMps = maxSpeedMps,
            elevationGainMeters = elevationGainMeters,
            notes = notes.trim(),
            isManual = isManual
        )
        val pointEntities = points.mapIndexed { index, pt ->
            RoutePointEntity(
                workoutId = 0L,
                latitude = pt.latitude,
                longitude = pt.longitude,
                altitude = pt.altitude,
                timestampMillis = pt.timestampMillis,
                speedMps = pt.speedMps,
                sequenceIndex = index
            )
        }
        return workoutDao.insertWorkoutWithPoints(entity, pointEntities)
    }

    suspend fun restoreWorkout(item: WorkoutWithPoints): Long {
        return workoutDao.insertWorkoutWithPoints(
            item.workout.copy(id = 0L),
            item.sortedPoints.map { it.copy(id = 0L, workoutId = 0L) }
        )
    }

    suspend fun updateWorkoutMeta(id: Long, title: String, notes: String) {
        workoutDao.updateWorkoutMeta(id, title.trim(), notes.trim())
    }

    suspend fun deleteWorkout(id: Long) {
        workoutDao.deleteWorkoutById(id)
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        val updated = transform(_preferences.value)
        _preferences.value = updated
        savePreferences(updated)
    }

    private fun loadPreferences(): UserPreferences {
        val langCode = prefs.getString(KEY_LANG, AppLanguage.AR.code) ?: AppLanguage.AR.code
        val unitCode = prefs.getString(KEY_UNIT, DistanceUnit.KM.code) ?: DistanceUnit.KM.code
        return UserPreferences(
            language = if (langCode == AppLanguage.EN.code) AppLanguage.EN else AppLanguage.AR,
            unit = if (unitCode == DistanceUnit.MI.code) DistanceUnit.MI else DistanceUnit.KM,
            weeklyDistanceGoalKm = prefs.getFloat(KEY_WEEKLY_DIST, 25f),
            weeklyWorkoutsGoal = prefs.getInt(KEY_WEEKLY_COUNT, 4),
            dailyCalorieGoal = prefs.getInt(KEY_DAILY_CAL, 450),
            bodyWeightKg = prefs.getFloat(KEY_WEIGHT_KG, 72f),
            darkMode = prefs.getBoolean(KEY_DARK_MODE, false)
        )
    }

    private fun savePreferences(p: UserPreferences) {
        prefs.edit()
            .putString(KEY_LANG, p.language.code)
            .putString(KEY_UNIT, p.unit.code)
            .putFloat(KEY_WEEKLY_DIST, p.weeklyDistanceGoalKm)
            .putInt(KEY_WEEKLY_COUNT, p.weeklyWorkoutsGoal)
            .putInt(KEY_DAILY_CAL, p.dailyCalorieGoal)
            .putFloat(KEY_WEIGHT_KG, p.bodyWeightKg)
            .putBoolean(KEY_DARK_MODE, p.darkMode)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "sport_tracker_prefs"
        private const val KEY_LANG = "pref_lang"
        private const val KEY_UNIT = "pref_unit"
        private const val KEY_WEEKLY_DIST = "pref_weekly_dist_km"
        private const val KEY_WEEKLY_COUNT = "pref_weekly_workouts"
        private const val KEY_DAILY_CAL = "pref_daily_cal"
        private const val KEY_WEIGHT_KG = "pref_weight_kg"
        private const val KEY_DARK_MODE = "pref_dark_mode"
    }
}
