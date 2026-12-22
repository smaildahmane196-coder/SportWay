package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.DistanceUnit
import com.example.model.PersonalRecords
import com.example.model.SummaryStats
import com.example.model.UserPreferences
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandMint
import com.example.ui.theme.InterFontFamily
import com.example.util.SportFormatters
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(
    preferences: UserPreferences,
    summaryStats: SummaryStats,
    records: PersonalRecords,
    strings: AppStrings,
    onUpdateWeeklyDistance: (Float) -> Unit,
    onUpdateWeeklyWorkouts: (Int) -> Unit,
    onUpdateDailyCalories: (Int) -> Unit,
    onUpdateBodyWeight: (Float) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleUnit: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val unit = preferences.unit

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = strings.goalsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Personal Records Grid
            SectionHeader(title = strings.recordsTitle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RecordCard(
                    label = strings.recordLongestRun,
                    value = SportFormatters.formatDistanceShort(records.longestDistanceMeters, unit, strings),
                    icon = Icons.Filled.Route,
                    accent = BrandBlue,
                    bg = BrandBlueSoft,
                    modifier = Modifier.weight(1f)
                )
                RecordCard(
                    label = strings.recordFastestPace,
                    value = "${SportFormatters.formatPace(records.fastestPaceSecondsPerKm, unit)} ${SportFormatters.paceUnitLabel(unit, strings)}",
                    icon = Icons.Filled.Speed,
                    accent = BrandGreen,
                    bg = BrandMint,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RecordCard(
                    label = strings.recordLongestSession,
                    value = SportFormatters.formatDurationCompact(records.longestDurationSeconds, strings),
                    icon = Icons.Filled.Schedule,
                    accent = Color(0xFF0891B2),
                    bg = Color(0xFFE0F2FE),
                    modifier = Modifier.weight(1f)
                )
                RecordCard(
                    label = strings.recordMostCalories,
                    value = "${records.maxCalories} ${strings.kcalUnit}",
                    icon = Icons.Filled.LocalFireDepartment,
                    accent = Color(0xFFD97706),
                    bg = Color(0xFFFEF3C7),
                    modifier = Modifier.weight(1f)
                )
            }

            // Targets Sliders Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GoalSliderRow(
                        label = strings.weeklyDistanceGoal,
                        valueText = "${preferences.weeklyDistanceGoalKm.roundToInt()} ${strings.kmUnit}",
                        value = preferences.weeklyDistanceGoalKm,
                        valueRange = 5f..120f,
                        onValueChange = onUpdateWeeklyDistance
                    )
                    GoalSliderRow(
                        label = strings.weeklyWorkoutsGoal,
                        valueText = "${preferences.weeklyWorkoutsGoal}",
                        value = preferences.weeklyWorkoutsGoal.toFloat(),
                        valueRange = 1f..14f,
                        onValueChange = { onUpdateWeeklyWorkouts(it.roundToInt()) }
                    )
                    GoalSliderRow(
                        label = strings.dailyCalorieGoal,
                        valueText = "${preferences.dailyCalorieGoal} ${strings.kcalUnit}",
                        value = preferences.dailyCalorieGoal.toFloat(),
                        valueRange = 150f..1500f,
                        onValueChange = { onUpdateDailyCalories((it / 50f).roundToInt() * 50) }
                    )
                    GoalSliderRow(
                        label = strings.bodyWeightLabel,
                        valueText = "${preferences.bodyWeightKg.roundToInt()} kg",
                        value = preferences.bodyWeightKg,
                        valueRange = 35f..160f,
                        onValueChange = { onUpdateBodyWeight(it.roundToInt().toFloat()) }
                    )
                }
            }

            // Preferences Card
            SectionHeader(title = strings.preferencesTitle)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PreferenceActionRow(
                        icon = Icons.Filled.Language,
                        title = strings.languageSetting,
                        value = if (preferences.language == AppLanguage.AR) "العربية" else "English",
                        testTag = "pref_language_row",
                        onClick = onToggleLanguage
                    )
                    PreferenceActionRow(
                        icon = Icons.Filled.Straighten,
                        title = strings.unitSetting,
                        value = if (preferences.unit == DistanceUnit.KM) strings.kmUnit else strings.miUnit,
                        testTag = "pref_unit_row",
                        onClick = onToggleUnit
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BrandBlueSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DarkMode,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = strings.darkModeSetting,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Switch(
                            checked = preferences.darkMode,
                            onCheckedChange = onToggleDarkMode,
                            colors = SwitchDefaults.colors(checkedTrackColor = BrandGreen),
                            modifier = Modifier.testTag("pref_dark_mode_switch")
                        )
                    }
                }
            }

            // Share Weekly Report Button
            Button(
                onClick = {
                    val report = buildString {
                        appendLine("Sport Tracker — ${strings.weeklyChartTitle}")
                        appendLine("${strings.statWorkouts}: ${summaryStats.weeklyWorkoutsCount}")
                        appendLine("${strings.statDistance}: ${SportFormatters.formatDistanceShort(summaryStats.weeklyDistanceMeters, unit, strings)}")
                        appendLine("${strings.statCalories}: ${summaryStats.totalCalories} ${strings.kcalUnit}")
                        appendLine("${strings.streakLabel}: ${summaryStats.streakDays} ${strings.daysUnit}")
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, strings.shareSummaryBtn))
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("share_weekly_report_button")
            ) {
                Icon(imageVector = Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = strings.shareSummaryBtn, style = MaterialTheme.typography.labelLarge)
            }

            // Honest local storage notice
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.localStorageNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = value,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GoalSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(shape = RoundedCornerShape(10.dp), color = BrandMint) {
                Text(
                    text = valueText,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = BrandGreen,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = BrandBlue,
                activeTrackColor = BrandBlue,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
    }
}

@Composable
private fun PreferenceActionRow(
    icon: ImageVector,
    title: String,
    value: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BrandBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
