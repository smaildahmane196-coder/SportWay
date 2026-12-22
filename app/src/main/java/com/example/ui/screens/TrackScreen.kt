package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppStrings
import com.example.model.LiveTrackingState
import com.example.model.SportType
import com.example.model.TrackingStatus
import com.example.model.UserPreferences
import com.example.ui.components.MetricStatCard
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.RouteMapView
import com.example.ui.components.SportSelectorRow
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandMint
import com.example.ui.theme.InterFontFamily
import com.example.util.SportFormatters
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TrackScreen(
    liveState: LiveTrackingState,
    preferences: UserPreferences,
    strings: AppStrings,
    onSelectSport: (SportType) -> Unit,
    onLocationPermissionResult: (Boolean) -> Unit,
    onRefreshPermission: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
    onFinishSave: (title: String, notes: String) -> Unit,
    onOpenManualEntry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unit = preferences.unit
    var showSaveDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onLocationPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        onRefreshPermission()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row with status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.liveTrackingTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                val (badgeBg, badgeFg, badgeText) = when (liveState.status) {
                    TrackingStatus.TRACKING -> Triple(BrandMint, BrandGreen, strings.trackingActiveBadge)
                    TrackingStatus.PAUSED -> Triple(Color(0xFFFEF3C7), Color(0xFFD97706), strings.trackingPausedBadge)
                    TrackingStatus.IDLE -> Triple(BrandBlueSoft, BrandBlue, strings.trackingReadyBadge)
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = badgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PulsingStatusDot(color = badgeFg)
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeFg
                        )
                    }
                }
            }

            // Sport selector (locked while active)
            if (liveState.status == TrackingStatus.IDLE) {
                SportSelectorRow(
                    selectedSport = liveState.sportType,
                    strings = strings,
                    includeAllOption = false,
                    onSelectSport = { if (it != null) onSelectSport(it) }
                )
            }

            // Runtime Location Permission Card
            AnimatedVisibility(visible = !liveState.hasLocationPermission) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFEF3C7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOff,
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.gpsPermissionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF92400E)
                            )
                            Text(
                                text = strings.gpsPermissionDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB45309)
                            )
                        }
                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("enable_gps_button")
                        ) {
                            Text(
                                text = strings.btnEnableLocation,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // Interactive Live Route Map
            RouteMapView(
                routePoints = liveState.routePoints,
                currentLocation = liveState.currentLocation,
                gpsSignalState = liveState.gpsSignalState,
                accuracyMeters = liveState.accuracyMeters,
                strings = strings,
                isLiveTracking = liveState.status != TrackingStatus.IDLE,
                showControls = true,
                modifier = Modifier.height(250.dp)
            )

            // Hero Timer Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${strings.sportName(liveState.sportType)} • ${liveState.routePoints.size} ${strings.routePointsLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = liveState.sportType.color
                    )
                    Text(
                        text = SportFormatters.formatDurationClock(liveState.elapsedSeconds),
                        style = MaterialTheme.typography.displayLarge,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Live Telemetry Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    label = strings.statDistance,
                    value = SportFormatters.formatDistanceValue(liveState.distanceMeters, unit),
                    unit = SportFormatters.unitLabel(unit, strings),
                    icon = Icons.Filled.Route,
                    accentColor = BrandBlue,
                    containerColor = BrandBlueSoft,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = strings.statAvgPace,
                    value = SportFormatters.formatPace(liveState.avgPaceSecondsPerKm, unit),
                    unit = SportFormatters.paceUnitLabel(unit, strings),
                    icon = Icons.Filled.Timer,
                    accentColor = BrandGreen,
                    containerColor = BrandMint,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    label = strings.statSpeed,
                    value = SportFormatters.formatSpeed(liveState.currentSpeedMps, unit),
                    unit = SportFormatters.speedUnitLabel(unit, strings),
                    icon = Icons.Filled.Speed,
                    accentColor = Color(0xFF0891B2),
                    containerColor = Color(0xFFE0F2FE),
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = strings.statCalories,
                    value = liveState.calories.toString(),
                    unit = strings.kcalUnit,
                    icon = Icons.Filled.LocalFireDepartment,
                    accentColor = Color(0xFFD97706),
                    containerColor = Color(0xFFFEF3C7),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    label = strings.statElevation,
                    value = "${liveState.elevationGainMeters.roundToInt()}",
                    unit = strings.metersUnit,
                    icon = Icons.Filled.Terrain,
                    accentColor = Color(0xFF7C3AED),
                    containerColor = Color(0xFFF3E8FF),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(106.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedButton(
                            onClick = onOpenManualEntry,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("track_manual_entry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = strings.logManual,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Primary Action Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (liveState.status) {
                    TrackingStatus.IDLE -> {
                        Button(
                            onClick = onStart,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .testTag("track_start_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = strings.btnStart,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 17.sp
                            )
                        }
                    }

                    TrackingStatus.TRACKING -> {
                        Button(
                            onClick = onPause,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .testTag("track_pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(text = strings.btnPause, style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = {
                                onPause()
                                showSaveDialog = true
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .testTag("track_finish_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(text = strings.btnFinish, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    TrackingStatus.PAUSED -> {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFEE2E2),
                            modifier = Modifier.size(56.dp),
                            onClick = { showDiscardDialog = true }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.testTag("track_discard_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = strings.btnDiscard,
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onResume,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .testTag("track_resume_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(text = strings.btnResume, style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = { showSaveDialog = true },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .testTag("track_save_paused_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(text = strings.btnSave, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        val defaultTitle = String.format(
            Locale.getDefault(),
            strings.defaultWorkoutTitle,
            strings.sportName(liveState.sportType)
        )
        var title by remember { mutableStateOf(defaultTitle) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(text = strings.saveWorkoutTitle, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BrandMint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = SportFormatters.formatDurationClock(liveState.elapsedSeconds),
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = BrandGreen
                            )
                            Text(
                                text = SportFormatters.formatDistanceShort(liveState.distanceMeters, unit, strings),
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlue
                            )
                            Text(
                                text = "${liveState.calories} ${strings.kcalUnit}",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD97706)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(strings.workoutTitleHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_workout_title_input")
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(strings.workoutNotesHint) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_workout_notes_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveDialog = false
                        onFinishSave(title.ifBlank { defaultTitle }, notes)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                    modifier = Modifier.testTag("confirm_save_workout_button")
                ) {
                    Text(strings.btnSave)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(strings.btnCancel)
                }
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(strings.discardConfirmTitle) },
            text = { Text(strings.discardConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        onDiscard()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text(strings.btnDiscard)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(strings.btnCancel)
                }
            }
        )
    }
}
