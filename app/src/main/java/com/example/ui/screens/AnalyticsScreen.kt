package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.StudySyncUiState
import com.example.ui.StudySyncUtils
import com.example.ui.components.StudySyncCard
import com.example.ui.components.StudySyncPill
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.StudySyncTextTokens
import com.example.ui.theme.StudySyncTheme
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    uiState: StudySyncUiState,
    onSelectTimeframe: (String) -> Unit
) {
    val colors = StudySyncTheme.colors
    val is30Days = uiState.analyticsTimeframe == "30 Days"
    val prefs = uiState.preferences

    val weeklyTotal = uiState.weeklyHoursByDay.sum()
    val totalLoggedHours = ((prefs.totalFocusMinutes / 60f) + uiState.studyBlocks
        .filter { it.completed }
        .sumOf { StudySyncUtils.durationHours(it.startTime, it.endTime).toDouble() }
        .toFloat())
    val displayStudyTime = if (is30Days) maxOf(weeklyTotal, totalLoggedHours) else weeklyTotal

    val streakCount = prefs.currentStreak
    val focusStreak = "$streakCount ${if (streakCount == 1) "day" else "days"}"
    val completedCount = uiState.tasks.count { it.completed }
    val totalTasks = uiState.tasks.size
    val onTimePct = if (totalTasks == 0) 0 else ((completedCount.toFloat() / totalTasks.toFloat()) * 100f).roundToInt()
    val sessionCount = prefs.focusSessionsCompleted
    val avgFocusMinutes = if (sessionCount > 0) (prefs.totalFocusMinutes / sessionCount) else 0

    val chartHours = uiState.weeklyHoursByDay

    // Compute real subject breakdown strictly from completed study blocks (plus Focus Mode logged minutes if any)
    val subjectPalette = listOf(
        colors.primaryAccent,
        colors.secondaryAccent,
        colors.success,
        colors.warning
    )
    val completedBySubject = uiState.studyBlocks
        .filter { it.completed }
        .groupBy { it.category.ifBlank { "General Study" } }
        .mapValues { (_, list) ->
            list.sumOf { StudySyncUtils.durationHours(it.startTime, it.endTime).toDouble() }.toFloat()
        }
        .toMutableMap()
    if (prefs.totalFocusMinutes > 0) {
        val focusSubj = uiState.timer.focusSubject.ifBlank { "Focus Sessions" }
        val focusHrs = prefs.totalFocusMinutes / 60f
        completedBySubject[focusSubj] = (completedBySubject[focusSubj] ?: 0f) + focusHrs
    }
    val totalSubjectHours = completedBySubject.values.sum()
    val subjects = if (totalSubjectHours > 0f) {
        completedBySubject.entries
            .sortedByDescending { it.value }
            .mapIndexed { index, (name, hrs) ->
                val pct = ((hrs / totalSubjectHours) * 100f).roundToInt().coerceIn(0, 100)
                SubjectBreakdown(
                    name = name,
                    hours = hrs,
                    percent = pct,
                    barColor = subjectPalette[index % subjectPalette.size]
                )
            }
    } else {
        emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header + Timeframe toggle
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 600.dp
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Productivity Analytics",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Monitor study consistency, focus session streaks, and subject balance.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceMuted
                        )
                    }
                    TimeframeToggle(
                        selected = uiState.analyticsTimeframe,
                        onSelect = onSelectTimeframe
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Productivity Analytics",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Monitor study consistency, focus session streaks, and subject balance.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted
                        )
                    }
                    TimeframeToggle(
                        selected = uiState.analyticsTimeframe,
                        onSelect = onSelectTimeframe
                    )
                }
            }
        }

        // 4 Summary Metrics
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cols = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 360.dp -> 2
                else -> 1
            }
            val metrics = listOf(
                AnalyticsStat(
                    label = if (is30Days) "Total Study Time" else "Weekly Study Time",
                    value = String.format(Locale.US, "%.1fh", displayStudyTime),
                    pillText = if (prefs.totalFocusMinutes > 0) "${prefs.totalFocusMinutes}m focused" else "No sessions yet",
                    pillBg = colors.successTint,
                    pillFg = colors.successText
                ),
                AnalyticsStat(
                    label = "Focus Streak",
                    value = focusStreak,
                    pillText = "Level ${prefs.level} · ${prefs.xp} XP",
                    pillBg = MaterialTheme.colorScheme.primaryContainer,
                    pillFg = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                AnalyticsStat(
                    label = "Task Completion",
                    value = "$onTimePct%",
                    pillText = "$completedCount of $totalTasks tasks",
                    pillBg = colors.successTint,
                    pillFg = colors.successText
                ),
                AnalyticsStat(
                    label = "Avg Focus Session",
                    value = "${avgFocusMinutes}m",
                    pillText = "$sessionCount ${if (sessionCount == 1) "session" else "sessions"}",
                    pillBg = MaterialTheme.colorScheme.secondaryContainer,
                    pillFg = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                metrics.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { stat ->
                            StudySyncCard(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Text(
                                    text = stat.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onSurfaceMuted
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stat.value,
                                    style = StudySyncTextTokens.DisplayLarge,
                                    color = colors.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                StudySyncPill(
                                    text = stat.pillText,
                                    containerColor = stat.pillBg,
                                    contentColor = stat.pillFg
                                )
                            }
                        }
                    }
                }
            }
        }

        // Charts Grid
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val twoCol = maxWidth >= 840.dp
            if (twoCol) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    DailyTrendCard(
                        hours = chartHours,
                        is30Days = is30Days,
                        modifier = Modifier.weight(0.58f)
                    )
                    SubjectBalanceCard(
                        subjects = subjects,
                        modifier = Modifier.weight(0.42f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    DailyTrendCard(
                        hours = chartHours,
                        is30Days = is30Days,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SubjectBalanceCard(
                        subjects = subjects,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeframeToggle(
    selected: String,
    onSelect: (String) -> Unit
) {
    val colors = StudySyncTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("This Week", "30 Days").forEach { option ->
                val isSelected = selected == option
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) colors.surface else colors.surfaceSubtle,
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .testTag("analytics_timeframe_${option.replace(" ", "_")}")
                        .clickable { onSelect(option) }
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) colors.onSurface else colors.onSurfaceMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyTrendCard(
    hours: List<Float>,
    is30Days: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    StudySyncCard(modifier = modifier, contentPadding = PaddingValues(18.dp)) {
        Text(
            text = "Daily Focus & Study Trend",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onSurface
        )
        Text(
            text = if (is30Days) {
                "Average daily hours logged over the past 30 days"
            } else {
                "Hours logged per day across the current week"
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceMuted
        )
        Spacer(modifier = Modifier.height(16.dp))
        WeeklyBarChart(
            hoursByDay = hours,
            highlightedIndex = StudySyncUtils.todayDayIndex(),
            chartHeightDp = 176
        )
    }
}

@Composable
private fun SubjectBalanceCard(
    subjects: List<SubjectBreakdown>,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    StudySyncCard(modifier = modifier, contentPadding = PaddingValues(18.dp)) {
        Text(
            text = "Time by Subject",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onSurface
        )
        Text(
            text = "Distribution across your completed sessions",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceMuted
        )
        Spacer(modifier = Modifier.height(16.dp))
        if (subjects.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceSubtle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "0.0h logged yet. Complete a focus session or study block to track your subject breakdown.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                subjects.forEach { subj ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = subj.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = String.format(Locale.US, "%.1fh (%d%%)", subj.hours, subj.percent),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.onSurfaceMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceSubtle)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((subj.percent / 100f).coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(subj.barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class AnalyticsStat(
    val label: String,
    val value: String,
    val pillText: String,
    val pillBg: Color,
    val pillFg: Color
)

private data class SubjectBreakdown(
    val name: String,
    val hours: Float,
    val percent: Int,
    val barColor: Color
)
