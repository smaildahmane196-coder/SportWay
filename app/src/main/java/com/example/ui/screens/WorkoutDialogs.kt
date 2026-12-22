package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.WorkoutWithPoints
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.DistanceUnit
import com.example.model.GpsSignalState
import com.example.model.LatLngPoint
import com.example.model.SportType
import com.example.ui.components.MetricStatCard
import com.example.ui.components.RouteMapView
import com.example.ui.components.SportSelectorRow
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandMint
import com.example.util.SportFormatters
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailBottomSheet(
    item: WorkoutWithPoints,
    unit: DistanceUnit,
    language: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onUpdateMeta: (id: Long, title: String, notes: String) -> Unit,
    onDelete: (WorkoutWithPoints) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val w = item.workout
    val sport = SportType.fromId(w.sportType)
    val latLngPoints = remember(item.points) {
        item.sortedPoints.map {
            LatLngPoint(it.latitude, it.longitude, it.altitude, it.timestampMillis, it.speedMps)
        }
    }

    var isEditing by remember { mutableStateOf(false) }
    var editedTitle by remember(w.id) { mutableStateOf(w.title) }
    var editedNotes by remember(w.id) { mutableStateOf(w.notes) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(sport.color.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = sport.icon,
                            contentDescription = strings.sportName(sport),
                            tint = sport.color,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = w.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${strings.sportName(sport)} • ${SportFormatters.formatDateTime(w.startedAtMillis, language)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = strings.btnCancel)
                }
            }

            // Route Map Preview if GPS points exist
            if (latLngPoints.size >= 2) {
                RouteMapView(
                    routePoints = latLngPoints,
                    currentLocation = null,
                    gpsSignalState = GpsSignalState.GOOD,
                    accuracyMeters = null,
                    strings = strings,
                    isLiveTracking = false,
                    showControls = true,
                    modifier = Modifier.height(220.dp)
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.noRouteRecorded,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // Metrics Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    label = strings.statDistance,
                    value = SportFormatters.formatDistanceValue(w.distanceMeters, unit),
                    unit = SportFormatters.unitLabel(unit, strings),
                    icon = Icons.Filled.Route,
                    accentColor = BrandBlue,
                    containerColor = BrandBlueSoft,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = strings.statTime,
                    value = SportFormatters.formatDurationClock(w.durationSeconds),
                    unit = "",
                    icon = Icons.Filled.Schedule,
                    accentColor = BrandGreen,
                    containerColor = BrandMint,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    label = strings.statAvgPace,
                    value = SportFormatters.formatPace(w.avgPaceSecondsPerKm, unit),
                    unit = SportFormatters.paceUnitLabel(unit, strings),
                    icon = Icons.Filled.Timer,
                    accentColor = Color(0xFF0891B2),
                    containerColor = Color(0xFFE0F2FE),
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = strings.statCalories,
                    value = w.calories.toString(),
                    unit = strings.kcalUnit,
                    icon = Icons.Filled.LocalFireDepartment,
                    accentColor = Color(0xFFD97706),
                    containerColor = Color(0xFFFEF3C7),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    label = strings.statSpeed,
                    value = SportFormatters.formatSpeed(w.maxSpeedMps, unit),
                    unit = SportFormatters.speedUnitLabel(unit, strings),
                    icon = Icons.Filled.Speed,
                    accentColor = BrandBlue,
                    containerColor = BrandBlueSoft,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = strings.statElevation,
                    value = "${w.elevationGainMeters.roundToInt()}",
                    unit = strings.metersUnit,
                    icon = Icons.Filled.Terrain,
                    accentColor = Color(0xFF7C3AED),
                    containerColor = Color(0xFFF3E8FF),
                    modifier = Modifier.weight(1f)
                )
            }

            // Notes / Edit block
            if (isEditing) {
                OutlinedTextField(
                    value = editedTitle,
                    onValueChange = { editedTitle = it },
                    label = { Text(strings.fieldTitle) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editedNotes,
                    onValueChange = { editedNotes = it },
                    label = { Text(strings.fieldNotes) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { isEditing = false },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(strings.btnCancel) }
                    Button(
                        onClick = {
                            if (editedTitle.isNotBlank()) {
                                onUpdateMeta(w.id, editedTitle, editedNotes)
                                isEditing = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(strings.btnSave) }
                }
            } else if (w.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.fieldNotes,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = w.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Bottom Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { isEditing = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(strings.btnEdit)
                }

                Button(
                    onClick = {
                        val summary = buildString {
                            appendLine("${w.title} (${strings.sportName(sport)})")
                            appendLine("${strings.statDistance}: ${SportFormatters.formatDistanceShort(w.distanceMeters, unit, strings)}")
                            appendLine("${strings.statTime}: ${SportFormatters.formatDurationClock(w.durationSeconds)}")
                            appendLine("${strings.statAvgPace}: ${SportFormatters.formatPace(w.avgPaceSecondsPerKm, unit)} ${SportFormatters.paceUnitLabel(unit, strings)}")
                            appendLine("${strings.statCalories}: ${w.calories} ${strings.kcalUnit}")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, summary)
                        }
                        context.startActivity(Intent.createChooser(intent, strings.btnShare))
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(strings.btnShare)
                }

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier.height(48.dp).testTag("detail_delete_button")
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = strings.btnDelete,
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteConfirmTitle) },
            text = { Text(strings.deleteConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(item)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text(strings.btnDelete) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.btnCancel) }
            }
        )
    }
}

@Composable
fun ManualWorkoutDialog(
    unit: DistanceUnit,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        sportType: SportType,
        durationMinutes: Int,
        distanceMeters: Double,
        elevationMeters: Double,
        notes: String
    ) -> Unit
) {
    var selectedSport by remember { mutableStateOf(SportType.RUNNING) }
    var title by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("30") }
    var distanceText by remember { mutableStateOf("5.0") }
    var elevationText by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val unitLabel = SportFormatters.unitLabel(unit, strings)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.manualEntryTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.fieldSport,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SportSelectorRow(
                    selectedSport = selectedSport,
                    strings = strings,
                    includeAllOption = false,
                    onSelectSport = { if (it != null) selectedSport = it }
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.fieldTitle) },
                    placeholder = {
                        Text(String.format(Locale.getDefault(), strings.defaultWorkoutTitle, strings.sportName(selectedSport)))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manual_title_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.fieldDurationMin) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("manual_duration_input")
                    )

                    if (selectedSport.usesDistance) {
                        OutlinedTextField(
                            value = distanceText,
                            onValueChange = { distanceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("${strings.fieldDistance} ($unitLabel)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("manual_distance_input")
                        )
                    }
                }

                if (selectedSport.usesDistance) {
                    OutlinedTextField(
                        value = elevationText,
                        onValueChange = { elevationText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.fieldElevation) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.fieldNotes) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minutes = durationText.toIntOrNull() ?: 0
                    if (minutes <= 0) {
                        errorMsg = strings.invalidInputMsg
                        return@Button
                    }
                    val distanceVal = if (selectedSport.usesDistance) distanceText.toDoubleOrNull() ?: 0.0 else 0.0
                    val distanceMeters = distanceVal * unit.metersPerUnit
                    val elevationMeters = elevationText.toDoubleOrNull() ?: 0.0
                    val finalTitle = title.ifBlank {
                        String.format(Locale.getDefault(), strings.defaultWorkoutTitle, strings.sportName(selectedSport))
                    }
                    onSave(finalTitle, selectedSport, minutes, distanceMeters, elevationMeters, notes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                modifier = Modifier.testTag("manual_save_button")
            ) {
                Text(strings.btnSave)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.btnCancel)
            }
        }
    )
}
