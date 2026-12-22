package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.WorkoutWithPoints
import com.example.i18n.AppStrings
import com.example.model.DailyActivity
import com.example.model.DistanceUnit
import com.example.model.LiveTrackingState
import com.example.model.SportType
import com.example.model.SummaryStats
import com.example.model.TrackingStatus
import com.example.model.UserPreferences
import com.example.ui.components.MetricStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportSelectorRow
import com.example.ui.components.WeeklyActivityChartCard
import com.example.ui.components.WorkoutHistoryCard
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.BrandNavyDeep
import com.example.ui.theme.InterFontFamily
import com.example.util.SportFormatters
import java.util.Locale

@Composable
fun HomeScreen(
    preferences: UserPreferences,
    summaryStats: SummaryStats,
    weeklyActivity: List<DailyActivity>,
    recentWorkouts: List<WorkoutWithPoints>,
    liveState: LiveTrackingState,
    strings: AppStrings,
    onStartWorkout: (SportType) -> Unit,
    onOpenTrack: () -> Unit,
    onViewAllHistory: () -> Unit,
    onOpenManualEntry: () -> Unit,
    onWorkoutClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val unit = preferences.unit
    val goalMeters = preferences.weeklyDistanceGoalKm * 1000.0
    val rawProgress = if (goalMeters > 0) (summaryStats.weeklyDistanceMeters / goalMeters).toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
        label = "weekly_goal_progress"
    )
    val isTrackingActive = liveState.status != TrackingStatus.IDLE

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Signature Hero Banner Card (inspired directly by HTML .hero)
            item {
                HeroBannerCard(
                    strings = strings,
                    isTrackingActive = isTrackingActive,
                    liveState = liveState,
                    weeklyDistanceMeters = summaryStats.weeklyDistanceMeters,
                    weeklyGoalKm = preferences.weeklyDistanceGoalKm,
                    progress = animatedProgress,
                    unit = unit,
                    streakDays = summaryStats.streakDays,
                    onCtaClick = onOpenTrack
                )
            }

            // Quick Sport Launcher Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = strings.quickStartTitle)
                    SportSelectorRow(
                        selectedSport = liveState.sportType,
                        strings = strings,
                        includeAllOption = false,
                        onSelectSport = { sport ->
                            if (sport != null) onStartWorkout(sport)
                        }
                    )
                }
            }

            // KPI Summary 2x2 Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = strings.statsOverviewTitle)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricStatCard(
                            label = strings.statDistance,
                            value = SportFormatters.formatDistanceValue(summaryStats.totalDistanceMeters, unit),
                            unit = SportFormatters.unitLabel(unit, strings),
                            icon = Icons.Filled.Route,
                            accentColor = BrandBlue,
                            containerColor = BrandBlueSoft,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            label = strings.statTime,
                            value = SportFormatters.formatDurationCompact(summaryStats.totalDurationSeconds, strings),
                            unit = "",
                            icon = Icons.Filled.Schedule,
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
                            label = strings.statCalories,
                            value = summaryStats.totalCalories.toString(),
                            unit = strings.kcalUnit,
                            icon = Icons.Filled.LocalFireDepartment,
                            accentColor = Color(0xFFD97706),
                            containerColor = Color(0xFFFEF3C7),
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            label = strings.statWorkouts,
                            value = summaryStats.totalWorkouts.toString(),
                            unit = "",
                            icon = Icons.Filled.CheckCircle,
                            accentColor = Color(0xFF0891B2),
                            containerColor = Color(0xFFE0F2FE),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Weekly Activity Bar Chart
            item {
                WeeklyActivityChartCard(
                    dailyActivities = weeklyActivity,
                    unit = unit,
                    strings = strings
                )
            }

            // Recent Workouts Section
            item {
                SectionHeader(
                    title = strings.recentWorkoutsTitle,
                    actionLabel = if (recentWorkouts.isNotEmpty()) strings.viewAll else null,
                    onActionClick = onViewAllHistory
                )
            }

            if (recentWorkouts.isEmpty()) {
                item {
                    EmptyWorkoutsCard(
                        strings = strings,
                        onStartFirst = onOpenTrack,
                        onLogManual = onOpenManualEntry
                    )
                }
            } else {
                items(
                    items = recentWorkouts.take(4),
                    key = { it.workout.id }
                ) { entry ->
                    WorkoutHistoryCard(
                        item = entry,
                        unit = unit,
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
private fun HeroBannerCard(
    strings: AppStrings,
    isTrackingActive: Boolean,
    liveState: LiveTrackingState,
    weeklyDistanceMeters: Double,
    weeklyGoalKm: Float,
    progress: Float,
    unit: DistanceUnit,
    streakDays: Int,
    onCtaClick: () -> Unit
) {
    val goalMeters = weeklyGoalKm * 1000.0
    val goalDisplay = if (unit == DistanceUnit.MI) {
        String.format(Locale.US, "%.1f %s", weeklyGoalKm / 1.609344f, strings.miUnit)
    } else {
        String.format(Locale.US, "%.0f %s", weeklyGoalKm, strings.kmUnit)
    }
    val pct = (progress * 100).toInt()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        color = BrandNavy,
        shadowElevation = 4.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Athletic hero background artwork
            Image(
                painter = painterResource(id = R.drawable.img_hero_sport_1797940092344),
                contentDescription = strings.heroTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            // Signature gradient overlay matching HTML .hero:before
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to BrandNavyDeep.copy(alpha = 0.93f),
                                0.58f to BrandNavyDeep.copy(alpha = 0.72f),
                                1.0f to BrandNavyDeep.copy(alpha = 0.35f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Badge + Streak Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isTrackingActive) BrandGreen.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isTrackingActive) Color.White else BrandGreen)
                            )
                            Text(
                                text = if (isTrackingActive) {
                                    "${strings.trackingActiveBadge} • ${SportFormatters.formatDurationClock(liveState.elapsedSeconds)}"
                                } else {
                                    strings.heroBadge
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }

                    if (streakDays > 0) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFD97706).copy(alpha = 0.9f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Whatshot,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$streakDays ${strings.daysUnit}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Text(
                    text = strings.heroTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 2
                )

                Text(
                    text = strings.heroSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Weekly Goal Progress Glass Strip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.weeklyGoalLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "${SportFormatters.formatDistanceShort(weeklyDistanceMeters, unit, strings)} / $goalDisplay ($pct%)",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        }
                        LinearProgressIndicator(
                            progress = { if (goalMeters > 0) progress else 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = BrandGreen,
                            trackColor = Color.White.copy(alpha = 0.22f),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onCtaClick,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTrackingActive) BrandGreen else BrandBlue,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("hero_start_workout_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = if (isTrackingActive) strings.heroResumeCta else strings.heroStartCta,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyWorkoutsCard(
    strings: AppStrings,
    onStartFirst: () -> Unit,
    onLogManual: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_workouts_1797940098083),
                contentDescription = strings.emptyWorkoutsTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(148.dp)
                    .clip(RoundedCornerShape(18.dp))
            )

            Text(
                text = strings.emptyWorkoutsTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = strings.emptyWorkoutsSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartFirst,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_start_workout_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = strings.startFirstWorkout,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onLogManual,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_manual_entry_button")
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
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
