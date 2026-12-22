package com.example.ui

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SportTrackerDatabase
import com.example.data.SportTrackerRepository
import com.example.data.WorkoutWithPoints
import com.example.location.LocationTracker
import com.example.location.LocationUpdate
import com.example.model.AppTab
import com.example.model.DailyActivity
import com.example.model.GpsSignalState
import com.example.model.LatLngPoint
import com.example.model.LiveTrackingState
import com.example.model.PersonalRecords
import com.example.model.SportType
import com.example.model.SummaryStats
import com.example.model.TrackingStatus
import com.example.model.UserPreferences
import com.example.util.SportFormatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface UiEvent {
    data class ShowMessage(val message: String, val undoItem: WorkoutWithPoints? = null) : UiEvent
}

class SportTrackerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SportTrackerDatabase.getInstance(application)
    private val repository = SportTrackerRepository(database.workoutDao(), application)
    private val locationTracker = LocationTracker(application)

    val preferences: StateFlow<UserPreferences> = repository.preferences

    val workouts: StateFlow<List<WorkoutWithPoints>> = repository.workoutsWithPoints
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _historyFilter = MutableStateFlow<SportType?>(null)
    val historyFilter: StateFlow<SportType?> = _historyFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedWorkoutId = MutableStateFlow<Long?>(null)
    val selectedWorkoutId: StateFlow<Long?> = _selectedWorkoutId.asStateFlow()

    private val _liveState = MutableStateFlow(
        LiveTrackingState(
            hasLocationPermission = locationTracker.hasLocationPermission(),
            gpsSignalState = if (locationTracker.hasLocationPermission()) {
                GpsSignalState.SEARCHING
            } else {
                GpsSignalState.NO_PERMISSION
            }
        )
    )
    val liveState: StateFlow<LiveTrackingState> = _liveState.asStateFlow()

    private val _uiEvents = MutableSharedFlow<UiEvent>(extraBufferCapacity = 4)
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    val summaryStats: StateFlow<SummaryStats> = workouts
        .map { computeSummary(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SummaryStats())

    val weeklyActivity: StateFlow<List<DailyActivity>> = workouts
        .map { computeWeeklyActivity(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyDailyActivity())

    val personalRecords: StateFlow<PersonalRecords> = workouts
        .map { computePersonalRecords(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PersonalRecords())

    private var timerJob: Job? = null
    private var locationJob: Job? = null
    private var lastAcceptedLocation: Location? = null
    private var lastAltitude: Double? = null

    init {
        if (locationTracker.hasLocationPermission()) {
            startLocationUpdates()
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun setHistoryFilter(sportType: SportType?) {
        _historyFilter.value = sportType
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openWorkoutDetail(workoutId: Long?) {
        _selectedWorkoutId.value = workoutId
    }

    fun selectSportType(sportType: SportType) {
        if (_liveState.value.status == TrackingStatus.IDLE) {
            _liveState.update { it.copy(sportType = sportType) }
        }
    }

    fun startQuickWorkout(sportType: SportType) {
        if (_liveState.value.status == TrackingStatus.IDLE) {
            _liveState.update { it.copy(sportType = sportType) }
        }
        _selectedTab.value = AppTab.TRACK
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _liveState.update {
            it.copy(
                hasLocationPermission = granted,
                gpsSignalState = if (granted) GpsSignalState.SEARCHING else GpsSignalState.NO_PERMISSION
            )
        }
        if (granted) {
            startLocationUpdates()
        } else {
            locationJob?.cancel()
            locationJob = null
        }
    }

    fun refreshPermissionState() {
        val granted = locationTracker.hasLocationPermission()
        if (granted && !_liveState.value.hasLocationPermission) {
            onLocationPermissionResult(true)
        } else if (!granted && _liveState.value.hasLocationPermission) {
            onLocationPermissionResult(false)
        }
    }

    private fun startLocationUpdates() {
        locationJob?.cancel()
        locationJob = viewModelScope.launch {
            locationTracker.observeLocationUpdates().collect { update ->
                when (update) {
                    is LocationUpdate.SignalChanged -> {
                        _liveState.update { it.copy(gpsSignalState = update.state) }
                    }

                    is LocationUpdate.Fix -> handleLocationFix(update.location)
                }
            }
        }
    }

    private fun handleLocationFix(location: Location) {
        val signal = when {
            location.hasAccuracy() && location.accuracy <= 20f -> GpsSignalState.GOOD
            else -> GpsSignalState.WEAK
        }
        val newPoint = LatLngPoint(
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = if (location.hasAltitude()) location.altitude else 0.0,
            timestampMillis = location.time.takeIf { it > 0 } ?: System.currentTimeMillis(),
            speedMps = if (location.hasSpeed()) location.speed.coerceAtLeast(0f) else 0f
        )

        _liveState.update { current ->
            if (current.status != TrackingStatus.TRACKING) {
                current.copy(
                    currentLocation = newPoint,
                    accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                    gpsSignalState = signal
                )
            } else {
                // Accuracy gate for active route recording
                val isAccurateEnough = !location.hasAccuracy() || location.accuracy <= 40f
                if (!isAccurateEnough) {
                    return@update current.copy(
                        currentLocation = newPoint,
                        accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                        gpsSignalState = signal
                    )
                }

                val prev = lastAcceptedLocation
                var deltaMeters = 0.0
                var elevGain = 0.0
                var speed = newPoint.speedMps

                if (prev != null) {
                    deltaMeters = SportFormatters.haversineMeters(
                        prev.latitude, prev.longitude,
                        location.latitude, location.longitude
                    )
                    if (deltaMeters < 2.0) {
                        return@update current.copy(
                            currentLocation = newPoint,
                            accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                            gpsSignalState = signal,
                            currentSpeedMps = speed
                        )
                    }
                    val dtSeconds = ((location.time - prev.time) / 1000.0).coerceAtLeast(0.5)
                    if (!location.hasSpeed()) {
                        speed = (deltaMeters / dtSeconds).toFloat().coerceAtMost(45f)
                    }
                    if (location.hasAltitude()) {
                        val prevAlt = lastAltitude
                        if (prevAlt != null) {
                            val altDiff = location.altitude - prevAlt
                            if (altDiff in 0.8..35.0) {
                                elevGain = altDiff
                            }
                        }
                        lastAltitude = location.altitude
                    }
                } else if (location.hasAltitude()) {
                    lastAltitude = location.altitude
                }

                lastAcceptedLocation = location
                val newDist = current.distanceMeters + deltaMeters
                val newElev = current.elevationGainMeters + elevGain
                val newMaxSpeed = maxOf(current.maxSpeedMps, speed)
                val newCalories = SportFormatters.calculateCalories(
                    sportType = current.sportType,
                    durationSeconds = current.elapsedSeconds,
                    weightKg = preferences.value.bodyWeightKg,
                    distanceMeters = newDist
                )

                current.copy(
                    distanceMeters = newDist,
                    elevationGainMeters = newElev,
                    currentSpeedMps = speed,
                    maxSpeedMps = newMaxSpeed,
                    calories = newCalories,
                    routePoints = current.routePoints + newPoint.copy(speedMps = speed),
                    currentLocation = newPoint.copy(speedMps = speed),
                    accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                    gpsSignalState = signal
                )
            }
        }
    }

    fun startTracking() {
        val current = _liveState.value
        if (current.status == TrackingStatus.TRACKING) return

        val startTime = if (current.status == TrackingStatus.IDLE) System.currentTimeMillis() else current.startedAtMillis
        val seedPoints = if (current.status == TrackingStatus.IDLE && current.currentLocation != null) {
            listOf(current.currentLocation)
        } else {
            current.routePoints
        }
        if (current.status == TrackingStatus.IDLE) {
            lastAcceptedLocation = null
            lastAltitude = current.currentLocation?.altitude
        }

        _liveState.update {
            it.copy(
                status = TrackingStatus.TRACKING,
                startedAtMillis = startTime,
                routePoints = seedPoints
            )
        }

        if (locationTracker.hasLocationPermission() && locationJob?.isActive != true) {
            startLocationUpdates()
        }

        startTimer()
    }

    fun pauseTracking() {
        timerJob?.cancel()
        timerJob = null
        _liveState.update { it.copy(status = TrackingStatus.PAUSED, currentSpeedMps = 0f) }
    }

    fun resumeTracking() {
        startTracking()
    }

    fun discardTracking() {
        timerJob?.cancel()
        timerJob = null
        lastAcceptedLocation = null
        lastAltitude = null
        _liveState.update { current ->
            LiveTrackingState(
                sportType = current.sportType,
                currentLocation = current.currentLocation,
                accuracyMeters = current.accuracyMeters,
                gpsSignalState = current.gpsSignalState,
                hasLocationPermission = current.hasLocationPermission
            )
        }
    }

    fun finishAndSaveWorkout(title: String, notes: String, savedMessage: String) {
        val snapshot = _liveState.value
        if (snapshot.elapsedSeconds <= 0L && snapshot.distanceMeters <= 0.0) {
            discardTracking()
            return
        }
        viewModelScope.launch {
            repository.saveWorkout(
                title = title,
                sportType = snapshot.sportType,
                startedAtMillis = snapshot.startedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                durationSeconds = snapshot.elapsedSeconds.coerceAtLeast(1L),
                distanceMeters = snapshot.distanceMeters,
                elevationGainMeters = snapshot.elevationGainMeters,
                maxSpeedMps = snapshot.maxSpeedMps,
                notes = notes,
                isManual = snapshot.routePoints.size < 2,
                points = snapshot.routePoints
            )
            discardTracking()
            _selectedTab.value = AppTab.HISTORY
            _uiEvents.tryEmit(UiEvent.ShowMessage(savedMessage))
        }
    }

    fun logManualWorkout(
        title: String,
        sportType: SportType,
        durationMinutes: Int,
        distanceMeters: Double,
        elevationMeters: Double,
        notes: String,
        savedMessage: String
    ) {
        viewModelScope.launch {
            val durationSeconds = (durationMinutes * 60L).coerceAtLeast(60L)
            val avgSpeed = if (distanceMeters > 0) (distanceMeters / durationSeconds).toFloat() else 0f
            repository.saveWorkout(
                title = title,
                sportType = sportType,
                startedAtMillis = System.currentTimeMillis(),
                durationSeconds = durationSeconds,
                distanceMeters = distanceMeters,
                elevationGainMeters = elevationMeters,
                maxSpeedMps = avgSpeed,
                notes = notes,
                isManual = true,
                points = emptyList()
            )
            _uiEvents.tryEmit(UiEvent.ShowMessage(savedMessage))
        }
    }

    fun updateWorkoutMeta(id: Long, title: String, notes: String) {
        viewModelScope.launch {
            repository.updateWorkoutMeta(id, title, notes)
        }
    }

    fun deleteWorkout(item: WorkoutWithPoints, deletedMessage: String) {
        viewModelScope.launch {
            repository.deleteWorkout(item.workout.id)
            if (_selectedWorkoutId.value == item.workout.id) {
                _selectedWorkoutId.value = null
            }
            _uiEvents.tryEmit(UiEvent.ShowMessage(deletedMessage, undoItem = item))
        }
    }

    fun undoDelete(item: WorkoutWithPoints) {
        viewModelScope.launch {
            repository.restoreWorkout(item)
        }
    }

    fun toggleLanguage() {
        repository.updatePreferences { it.copy(language = it.language.toggled()) }
    }

    fun toggleUnit() {
        repository.updatePreferences { it.copy(unit = it.unit.toggled()) }
    }

    fun toggleDarkMode(enabled: Boolean) {
        repository.updatePreferences { it.copy(darkMode = enabled) }
    }

    fun updateWeeklyDistanceGoal(km: Float) {
        repository.updatePreferences { it.copy(weeklyDistanceGoalKm = km.coerceIn(5f, 150f)) }
    }

    fun updateWeeklyWorkoutsGoal(count: Int) {
        repository.updatePreferences { it.copy(weeklyWorkoutsGoal = count.coerceIn(1, 14)) }
    }

    fun updateDailyCalorieGoal(kcal: Int) {
        repository.updatePreferences { it.copy(dailyCalorieGoal = kcal.coerceIn(150, 2000)) }
    }

    fun updateBodyWeight(kg: Float) {
        repository.updatePreferences { it.copy(bodyWeightKg = kg.coerceIn(35f, 180f)) }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _liveState.update { current ->
                    if (current.status != TrackingStatus.TRACKING) return@update current
                    val nextSeconds = current.elapsedSeconds + 1L
                    val nextCalories = SportFormatters.calculateCalories(
                        sportType = current.sportType,
                        durationSeconds = nextSeconds,
                        weightKg = preferences.value.bodyWeightKg,
                        distanceMeters = current.distanceMeters
                    )
                    current.copy(
                        elapsedSeconds = nextSeconds,
                        calories = nextCalories
                    )
                }
            }
        }
    }

    private fun computeSummary(items: List<WorkoutWithPoints>): SummaryStats {
        if (items.isEmpty()) return SummaryStats()
        val now = Calendar.getInstance()
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val startOfWeek = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }.timeInMillis

        var totalDist = 0.0
        var totalDur = 0L
        var totalCal = 0
        var weekDist = 0.0
        var weekCount = 0
        var todayCal = 0
        val activeDayKeys = mutableSetOf<Int>()

        val cal = Calendar.getInstance()
        items.forEach { entry ->
            val w = entry.workout
            totalDist += w.distanceMeters
            totalDur += w.durationSeconds
            totalCal += w.calories
            if (w.startedAtMillis >= startOfWeek) {
                weekDist += w.distanceMeters
                weekCount++
            }
            if (w.startedAtMillis >= startOfToday) {
                todayCal += w.calories
            }
            cal.timeInMillis = w.startedAtMillis
            activeDayKeys.add(cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR))
        }

        // Calculate consecutive active day streak ending today or yesterday
        var streak = 0
        val cursor = Calendar.getInstance().apply { timeInMillis = now.timeInMillis }
        val todayKey = cursor.get(Calendar.YEAR) * 1000 + cursor.get(Calendar.DAY_OF_YEAR)
        if (!activeDayKeys.contains(todayKey)) {
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (activeDayKeys.contains(cursor.get(Calendar.YEAR) * 1000 + cursor.get(Calendar.DAY_OF_YEAR))) {
            streak++
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }

        return SummaryStats(
            totalWorkouts = items.size,
            totalDistanceMeters = totalDist,
            totalDurationSeconds = totalDur,
            totalCalories = totalCal,
            weeklyDistanceMeters = weekDist,
            weeklyWorkoutsCount = weekCount,
            todayCalories = todayCal,
            streakDays = streak
        )
    }

    private fun computeWeeklyActivity(items: List<WorkoutWithPoints>): List<DailyActivity> {
        val result = MutableList(7) { idx ->
            val day = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -(6 - idx))
            }
            // Convert Calendar.DAY_OF_WEEK (Sun=1..Sat=7) -> 0=Mon..6=Sun
            val dow = day.get(Calendar.DAY_OF_WEEK)
            val mondayIdx = if (dow == Calendar.SUNDAY) 6 else dow - 2
            DailyActivity(
                dayIndex = mondayIdx,
                distanceKm = 0f,
                durationMinutes = 0,
                calories = 0,
                isToday = idx == 6
            )
        }

        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val weekStart = todayStart - 6L * 86_400_000L

        items.forEach { entry ->
            val w = entry.workout
            if (w.startedAtMillis >= weekStart && w.startedAtMillis < todayStart + 86_400_000L) {
                val bucket = (((w.startedAtMillis - weekStart) / 86_400_000L).toInt()).coerceIn(0, 6)
                val current = result[bucket]
                result[bucket] = current.copy(
                    distanceKm = current.distanceKm + (w.distanceMeters / 1000.0).toFloat(),
                    durationMinutes = current.durationMinutes + (w.durationSeconds / 60L).toInt(),
                    calories = current.calories + w.calories
                )
            }
        }
        return result
    }

    private fun computePersonalRecords(items: List<WorkoutWithPoints>): PersonalRecords {
        if (items.isEmpty()) return PersonalRecords()
        var longestDist = 0.0
        var fastestPace = 0
        var longestDur = 0L
        var maxCal = 0
        items.forEach { entry ->
            val w = entry.workout
            if (w.distanceMeters > longestDist) longestDist = w.distanceMeters
            if (w.durationSeconds > longestDur) longestDur = w.durationSeconds
            if (w.calories > maxCal) maxCal = w.calories
            if (w.avgPaceSecondsPerKm > 0 && w.distanceMeters >= 500.0) {
                if (fastestPace == 0 || w.avgPaceSecondsPerKm < fastestPace) {
                    fastestPace = w.avgPaceSecondsPerKm
                }
            }
        }
        return PersonalRecords(
            longestDistanceMeters = longestDist,
            fastestPaceSecondsPerKm = fastestPace,
            longestDurationSeconds = longestDur,
            maxCalories = maxCal
        )
    }

    private fun emptyDailyActivity(): List<DailyActivity> = List(7) { idx ->
        DailyActivity(dayIndex = idx, distanceKm = 0f, durationMinutes = 0, calories = 0, isToday = idx == 6)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        locationJob?.cancel()
    }
}
