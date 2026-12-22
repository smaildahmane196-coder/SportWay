package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorkoutWithPoints
import com.example.i18n.AppStrings
import com.example.model.SportType
import com.example.model.UserPreferences
import com.example.ui.components.SportSelectorRow
import com.example.ui.components.WorkoutHistoryCard
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.InterFontFamily
import com.example.util.SportFormatters

@Composable
fun HistoryScreen(
    workouts: List<WorkoutWithPoints>,
    selectedFilter: SportType?,
    searchQuery: String,
    preferences: UserPreferences,
    strings: AppStrings,
    onSelectFilter: (SportType?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onWorkoutClick: (Long) -> Unit,
    onStartFirst: () -> Unit,
    onOpenManualEntry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = remember(workouts, selectedFilter, searchQuery) {
        workouts.filter { item ->
            val matchesSport = selectedFilter == null || item.workout.sportType == selectedFilter.id
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                item.workout.title.lowercase().contains(q) ||
                item.workout.notes.lowercase().contains(q)
            matchesSport && matchesQuery
        }
    }

    val totalDist = filtered.sumOf { it.workout.distanceMeters }
    val totalCal = filtered.sumOf { it.workout.calories }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = strings.historyTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(strings.searchHint, style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = strings.btnCancel)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = BrandBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )
            }

            item {
                SportSelectorRow(
                    selectedSport = selectedFilter,
                    strings = strings,
                    includeAllOption = true,
                    onSelectSport = onSelectFilter
                )
            }

            if (filtered.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SummaryPillItem(
                                label = strings.statWorkouts,
                                value = filtered.size.toString(),
                                valueColor = MaterialTheme.colorScheme.onSurface
                            )
                            SummaryPillItem(
                                label = strings.statDistance,
                                value = SportFormatters.formatDistanceShort(totalDist, preferences.unit, strings),
                                valueColor = BrandBlue
                            )
                            SummaryPillItem(
                                label = strings.statCalories,
                                value = "$totalCal ${strings.kcalUnit}",
                                valueColor = BrandGreen
                            )
                        }
                    }
                }
            }

            if (workouts.isEmpty()) {
                item {
                    EmptyWorkoutsCard(
                        strings = strings,
                        onStartFirst = onStartFirst,
                        onLogManual = onOpenManualEntry
                    )
                }
            } else if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.noMatchingWorkouts,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filtered,
                    key = { it.workout.id }
                ) { entry ->
                    WorkoutHistoryCard(
                        item = entry,
                        unit = preferences.unit,
                        language = preferences.language,
                        strings = strings,
                        onClick = { onWorkoutClick(entry.workout.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryPillItem(
    label: String,
    value: String,
    valueColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
