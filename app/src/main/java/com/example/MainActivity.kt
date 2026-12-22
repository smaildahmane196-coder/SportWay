package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.stringsFor
import com.example.model.AppTab
import com.example.model.TrackingStatus
import com.example.ui.SportTrackerViewModel
import com.example.ui.UiEvent
import com.example.ui.components.BrandTopBar
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ManualWorkoutDialog
import com.example.ui.screens.TrackScreen
import com.example.ui.screens.WorkoutDetailBottomSheet
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.SportTrackerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SportTrackerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val layoutDirection = if (preferences.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                SportTrackerTheme(darkTheme = preferences.darkMode) {
                    SportTrackerApp(viewModel = viewModel)
                }
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun SportTrackerApp(viewModel: SportTrackerViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val strings = remember(preferences.language) { stringsFor(preferences.language) }
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val workouts by viewModel.workouts.collectAsStateWithLifecycle()
    val summaryStats by viewModel.summaryStats.collectAsStateWithLifecycle()
    val weeklyActivity by viewModel.weeklyActivity.collectAsStateWithLifecycle()
    val personalRecords by viewModel.personalRecords.collectAsStateWithLifecycle()
    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedWorkoutId by viewModel.selectedWorkoutId.collectAsStateWithLifecycle()

    var showManualDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel, strings.btnUndo) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = if (event.undoItem != null) strings.btnUndo else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && event.undoItem != null) {
                        viewModel.undoDelete(event.undoItem)
                    }
                }
            }
        }
    }

    // Handle back button on secondary tabs to return to Home
    if (selectedTab != AppTab.HOME) {
        BackHandler {
            viewModel.selectTab(AppTab.HOME)
        }
    }

    val destinations = remember(strings) {
        listOf(
            NavDestination(AppTab.HOME, strings.tabHome, Icons.Filled.Home, Icons.Outlined.Home),
            NavDestination(AppTab.TRACK, strings.tabTrack, Icons.Filled.MyLocation, Icons.Outlined.MyLocation),
            NavDestination(AppTab.HISTORY, strings.tabHistory, Icons.Filled.History, Icons.Outlined.History),
            NavDestination(AppTab.GOALS, strings.tabGoals, Icons.Filled.Flag, Icons.Outlined.Flag)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        destinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            val iconTint = if (dest.tab == AppTab.TRACK && liveState.status == TrackingStatus.TRACKING) {
                                BrandGreen
                            } else {
                                BrandBlue
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = iconTint,
                                    selectedTextColor = iconTint,
                                    indicatorColor = if (dest.tab == AppTab.TRACK && liveState.status == TrackingStatus.TRACKING) {
                                        Color(0xFFE9FBF3)
                                    } else {
                                        BrandBlueSoft
                                    },
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${dest.tab.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab == AppTab.HISTORY) {
                    FloatingActionButton(
                        onClick = { showManualDialog = true },
                        containerColor = BrandBlue,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("history_add_manual_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = strings.logManual
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets(0))
                    ) {
                        destinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BrandBlue,
                                    selectedTextColor = BrandBlue,
                                    indicatorColor = BrandBlueSoft
                                ),
                                modifier = Modifier.testTag("rail_${dest.tab.route}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    BrandTopBar(
                        strings = strings,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onOpenSettings = { viewModel.selectTab(AppTab.GOALS) }
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        Crossfade(
                            targetState = selectedTab,
                            animationSpec = tween(220),
                            label = "main_tab_crossfade"
                        ) { tab ->
                            when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    preferences = preferences,
                                    summaryStats = summaryStats,
                                    weeklyActivity = weeklyActivity,
                                    recentWorkouts = workouts,
                                    liveState = liveState,
                                    strings = strings,
                                    onStartWorkout = viewModel::startQuickWorkout,
                                    onOpenTrack = { viewModel.selectTab(AppTab.TRACK) },
                                    onViewAllHistory = { viewModel.selectTab(AppTab.HISTORY) },
                                    onOpenManualEntry = { showManualDialog = true },
                                    onWorkoutClick = { viewModel.openWorkoutDetail(it) }
                                )

                                AppTab.TRACK -> TrackScreen(
                                    liveState = liveState,
                                    preferences = preferences,
                                    strings = strings,
                                    onSelectSport = viewModel::selectSportType,
                                    onLocationPermissionResult = viewModel::onLocationPermissionResult,
                                    onRefreshPermission = viewModel::refreshPermissionState,
                                    onStart = viewModel::startTracking,
                                    onPause = viewModel::pauseTracking,
                                    onResume = viewModel::resumeTracking,
                                    onDiscard = viewModel::discardTracking,
                                    onFinishSave = { title, notes ->
                                        viewModel.finishAndSaveWorkout(title, notes, strings.workoutSavedMsg)
                                    },
                                    onOpenManualEntry = { showManualDialog = true }
                                )

                                AppTab.HISTORY -> HistoryScreen(
                                    workouts = workouts,
                                    selectedFilter = historyFilter,
                                    searchQuery = searchQuery,
                                    preferences = preferences,
                                    strings = strings,
                                    onSelectFilter = viewModel::setHistoryFilter,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onWorkoutClick = { viewModel.openWorkoutDetail(it) },
                                    onStartFirst = { viewModel.selectTab(AppTab.TRACK) },
                                    onOpenManualEntry = { showManualDialog = true }
                                )

                                AppTab.GOALS -> GoalsScreen(
                                    preferences = preferences,
                                    summaryStats = summaryStats,
                                    records = personalRecords,
                                    strings = strings,
                                    onUpdateWeeklyDistance = viewModel::updateWeeklyDistanceGoal,
                                    onUpdateWeeklyWorkouts = viewModel::updateWeeklyWorkoutsGoal,
                                    onUpdateDailyCalories = viewModel::updateDailyCalorieGoal,
                                    onUpdateBodyWeight = viewModel::updateBodyWeight,
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onToggleUnit = viewModel::toggleUnit,
                                    onToggleDarkMode = viewModel::toggleDarkMode
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val detailWorkout = remember(workouts, selectedWorkoutId) {
        selectedWorkoutId?.let { id -> workouts.firstOrNull { it.workout.id == id } }
    }
    if (detailWorkout != null) {
        WorkoutDetailBottomSheet(
            item = detailWorkout,
            unit = preferences.unit,
            language = preferences.language,
            strings = strings,
            onDismiss = { viewModel.openWorkoutDetail(null) },
            onUpdateMeta = viewModel::updateWorkoutMeta,
            onDelete = { item ->
                viewModel.deleteWorkout(item, strings.workoutDeletedMsg)
            }
        )
    }

    if (showManualDialog) {
        ManualWorkoutDialog(
            unit = preferences.unit,
            strings = strings,
            onDismiss = { showManualDialog = false },
            onSave = { title, sport, minutes, distMeters, elevMeters, notes ->
                showManualDialog = false
                viewModel.logManualWorkout(
                    title = title,
                    sportType = sport,
                    durationMinutes = minutes,
                    distanceMeters = distMeters,
                    elevationMeters = elevMeters,
                    notes = notes,
                    savedMessage = strings.workoutSavedMsg
                )
            }
        )
    }
}
