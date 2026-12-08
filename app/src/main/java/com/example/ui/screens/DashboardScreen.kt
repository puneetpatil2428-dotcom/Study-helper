package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.StudyBlockEntity
import com.example.data.local.TaskEntity
import com.example.ui.StudySyncUiState
import com.example.ui.StudySyncUtils
import com.example.ui.components.GradientProgressBar
import com.example.ui.components.StudySessionDialog
import com.example.ui.components.StudySyncCard
import com.example.ui.components.StudySyncOutlinedButton
import com.example.ui.components.StudySyncPill
import com.example.ui.components.StudySyncPrimaryButton
import com.example.ui.components.TaskCreateDialog
import com.example.ui.components.WeeklyBarChart
import com.example.ui.components.categoryBadgeColors
import com.example.ui.components.categoryDotColor
import com.example.ui.components.priorityBadgeColors
import com.example.ui.theme.StudySyncTextTokens
import com.example.ui.theme.StudySyncTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: StudySyncUiState,
    onToggleScheduleBlock: (StudyBlockEntity) -> Unit,
    onValidateSessionConflict: (String?, String, String, String) -> String?,
    onSaveStudyBlock: (String?, String, String, String, String, String, String) -> Unit,
    onDeleteStudyBlock: (String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onAddTask: (String, String, String, String, String, String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onOpenFocusMode: () -> Unit
) {
    val colors = StudySyncTheme.colors
    val query = uiState.searchQuery.trim().lowercase(Locale.US)
    var editingBlock by remember { mutableStateOf<StudyBlockEntity?>(null) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }

    if (showBlockDialog) {
        StudySessionDialog(
            initialBlock = editingBlock,
            defaultDay = StudySyncUtils.todayShortDayName(),
            showDaySelector = false,
            onValidateConflict = onValidateSessionConflict,
            onSave = onSaveStudyBlock,
            onDismiss = {
                showBlockDialog = false
                editingBlock = null
            }
        )
    }

    if (showTaskDialog) {
        TaskCreateDialog(
            showFullFields = false,
            onSave = onAddTask,
            onDismiss = { showTaskDialog = false }
        )
    }

    val filteredSchedule = remember(uiState.todayBlocks, query) {
        uiState.todayBlocks.filter {
            query.isEmpty() ||
                it.title.lowercase(Locale.US).contains(query) ||
                it.category.lowercase(Locale.US).contains(query)
        }
    }

    val filteredTasks = remember(uiState.dashboardTasks, query) {
        uiState.dashboardTasks.filter {
            query.isEmpty() || it.title.lowercase(Locale.US).contains(query)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Welcome Section
        item(key = "welcome") {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wideWelcome = maxWidth >= 620.dp
            val greeting = remember(uiState.preferences.displayName) {
                StudySyncUtils.greetingForName(uiState.preferences.displayName)
            }
            val todayFormatted = remember { StudySyncUtils.formattedTodayDate() }

            if (wideWelcome) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Ready to make today productive?",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceMuted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudySyncOutlinedButton(
                            text = "Add Study Block",
                            icon = Icons.Outlined.EventAvailable,
                            testTag = "quick_add_schedule_btn",
                            onClick = {
                                editingBlock = null
                                showBlockDialog = true
                            }
                        )
                        StudySyncPrimaryButton(
                            text = "Add Task",
                            icon = Icons.Outlined.Add,
                            testTag = "quick_add_task_btn",
                            onClick = { showTaskDialog = true }
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Ready to make today productive? · $todayFormatted",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudySyncOutlinedButton(
                            text = "Add Study Block",
                            icon = Icons.Outlined.EventAvailable,
                            testTag = "quick_add_schedule_btn",
                            onClick = {
                                editingBlock = null
                                showBlockDialog = true
                            }
                        )
                        StudySyncPrimaryButton(
                            text = "Add Task",
                            icon = Icons.Outlined.Add,
                            testTag = "quick_add_task_btn",
                            onClick = { showTaskDialog = true }
                        )
                    }
                }
            }
        }
        }

        // 4 Productivity Overview KPI Cards
        item(key = "kpi_grid") {
            KpiGridSection(uiState = uiState)
        }

        // Main Two-Column Content Grid on Wide Screens, Stacked on Compact
        item(key = "main_content") {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val twoColumn = maxWidth >= 840.dp
            if (twoColumn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(0.58f),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        TodayScheduleCard(
                            blocks = filteredSchedule,
                            onToggleBlock = onToggleScheduleBlock,
                            onEditBlock = {
                                editingBlock = it
                                showBlockDialog = true
                            },
                            onDeleteBlock = { onDeleteStudyBlock(it.id) },
                            onAddBlock = {
                                editingBlock = null
                                showBlockDialog = true
                            }
                        )
                        WeeklyStudyHoursCard(hoursByDay = uiState.weeklyHoursByDay)
                    }
                    Column(
                        modifier = Modifier.weight(0.42f),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        FocusTimerPreviewCard(
                            uiState = uiState,
                            onToggleTimer = onToggleTimer,
                            onResetTimer = onResetTimer,
                            onOpenFocusMode = onOpenFocusMode
                        )
                        TodayTasksCard(
                            tasks = filteredTasks,
                            pendingCount = uiState.dashboardTasks.count { !it.completed },
                            onToggleTask = onToggleTask,
                            onDeleteTask = { onDeleteTask(it.id) },
                            onAddTask = { showTaskDialog = true }
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    FocusTimerPreviewCard(
                        uiState = uiState,
                        onToggleTimer = onToggleTimer,
                        onResetTimer = onResetTimer,
                        onOpenFocusMode = onOpenFocusMode
                    )
                    TodayScheduleCard(
                        blocks = filteredSchedule,
                        onToggleBlock = onToggleScheduleBlock,
                        onEditBlock = {
                            editingBlock = it
                            showBlockDialog = true
                        },
                        onDeleteBlock = { onDeleteStudyBlock(it.id) },
                        onAddBlock = {
                            editingBlock = null
                            showBlockDialog = true
                        }
                    )
                    TodayTasksCard(
                        tasks = filteredTasks,
                        pendingCount = uiState.dashboardTasks.count { !it.completed },
                        onToggleTask = onToggleTask,
                        onDeleteTask = { onDeleteTask(it.id) },
                        onAddTask = { showTaskDialog = true }
                    )
                    WeeklyStudyHoursCard(hoursByDay = uiState.weeklyHoursByDay)
                }
            }
        }
        }
    }
}

@Composable
private fun KpiGridSection(uiState: StudySyncUiState) {
    val colors = StudySyncTheme.colors
    val todayIdx = StudySyncUtils.todayDayIndex()
    val prevDayHours = uiState.weeklyHoursByDay.getOrElse((todayIdx + 6) % 7) { 0f }
    val diffVsPrev = ((uiState.todayStudyHours - prevDayHours) * 10f).toInt() / 10f
    val diffText = if (uiState.todayStudyHours == 0f && prevDayHours == 0f) {
        "Goal: ${String.format(Locale.US, "%.1fh", uiState.preferences.dailyStudyTargetHours)}"
    } else {
        "${if (diffVsPrev >= 0) "+" else ""}${String.format(Locale.US, "%.1fh", diffVsPrev)} vs yest."
    }
    val score = uiState.productivityScorePercent
    val scoreBadgeText = when {
        score >= 75 -> "Strong pace"
        score >= 50 -> "On track"
        score > 0 -> "Building momentum"
        else -> "Start studying"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cols = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 360.dp -> 2
            else -> 1
        }
        val cards: List<@Composable (Modifier) -> Unit> = listOf(
            { mod ->
                KpiMetricCard(
                    title = "Tasks Completed",
                    value = uiState.dashboardCompletedTasks.toString(),
                    badgeText = "of ${uiState.dashboardTotalTasks} today",
                    badgeBg = colors.successTint,
                    badgeFg = colors.successText,
                    icon = Icons.Outlined.TaskAlt,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = mod
                )
            },
            { mod ->
                KpiMetricCard(
                    title = "Study Hours",
                    value = String.format(Locale.US, "%.1fh", uiState.todayStudyHours),
                    badgeText = diffText,
                    badgeBg = colors.successTint,
                    badgeFg = colors.successText,
                    icon = Icons.Outlined.Schedule,
                    iconBg = MaterialTheme.colorScheme.secondaryContainer,
                    iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = mod
                )
            },
            { mod ->
                KpiMetricCard(
                    title = "Focus Sessions",
                    value = uiState.preferences.focusSessionsCompleted.toString(),
                    badgeText = "${uiState.preferences.totalFocusMinutes} min logged",
                    badgeBg = colors.surfaceSubtle,
                    badgeFg = colors.onSurface,
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconBg = colors.warningTint,
                    iconFg = colors.warningText,
                    modifier = mod
                )
            },
            { mod ->
                StudySyncCard(modifier = mod, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Productivity Score",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.successTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = colors.successText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$score%",
                            style = StudySyncTextTokens.DisplayLarge,
                            color = colors.onSurface
                        )
                        StudySyncPill(
                            text = scoreBadgeText,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    GradientProgressBar(progress = score / 100f, heightDp = 7)
                }
            }
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            cards.chunked(cols).forEach { rowCards ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowCards.forEach { card -> card(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun KpiMetricCard(
    title: String,
    value: String,
    badgeText: String,
    badgeBg: Color,
    badgeFg: Color,
    icon: ImageVector,
    iconBg: Color,
    iconFg: Color,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    StudySyncCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconFg,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = StudySyncTextTokens.DisplayLarge,
                color = colors.onSurface
            )
            StudySyncPill(
                text = badgeText,
                containerColor = badgeBg,
                contentColor = badgeFg
            )
        }
    }
}

@Composable
private fun TodayScheduleCard(
    blocks: List<StudyBlockEntity>,
    onToggleBlock: (StudyBlockEntity) -> Unit,
    onEditBlock: (StudyBlockEntity) -> Unit,
    onDeleteBlock: (StudyBlockEntity) -> Unit,
    onAddBlock: () -> Unit
) {
    val colors = StudySyncTheme.colors
    StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Today's Schedule",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
                Text(
                    text = "Plan your study blocks and track completion",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted
                )
            }
            TextButton(onClick = onAddBlock) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Block")
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        if (blocks.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No study blocks scheduled yet. Tap + Add Block to plan your day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                blocks.forEach { block ->
                    val (badgeBg, badgeFg) = categoryBadgeColors(block.category)
                    val dotColor = categoryDotColor(block.category)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable { onToggleBlock(block) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (block.completed) colors.success else colors.surface)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (block.completed) colors.success else colors.outlineStrong,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (block.completed) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Completed",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = block.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDecoration = if (block.completed) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (block.completed) colors.onSurfaceMuted else colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${StudySyncUtils.formatTime12(block.startTime)} – ${StudySyncUtils.formatTime12(block.endTime)}",
                                        style = StudySyncTextTokens.MonoMedium,
                                        color = colors.onSurfaceMuted
                                    )
                                    StudySyncPill(
                                        text = block.category,
                                        containerColor = badgeBg,
                                        contentColor = badgeFg
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onEditBlock(block) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit ${block.title}",
                                    tint = colors.onSurfaceMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteBlock(block) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete ${block.title}",
                                    tint = colors.onSurfaceMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyStudyHoursCard(hoursByDay: List<Float>) {
    val colors = StudySyncTheme.colors
    val total = hoursByDay.sum()
    StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Weekly Study Hours",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
                Text(
                    text = "Recorded study and focus time across the current week",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.primaryAccent)
                )
                Text(
                    text = String.format(Locale.US, "%.1f hrs total", total),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        WeeklyBarChart(
            hoursByDay = hoursByDay,
            highlightedIndex = StudySyncUtils.todayDayIndex(),
            chartHeightDp = 152
        )
    }
}

@Composable
private fun FocusTimerPreviewCard(
    uiState: StudySyncUiState,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onOpenFocusMode: () -> Unit
) {
    val colors = StudySyncTheme.colors
    val timer = uiState.timer
    val cycleTotal = uiState.preferences.longBreakAfter.coerceAtLeast(2)
    val sessionNumber = (uiState.preferences.focusSessionsCompleted % cycleTotal) + 1

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                )
            )
            .clickable(onClick = onOpenFocusMode)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Focus Timer · Level ${uiState.preferences.level}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "${uiState.preferences.xp} XP · Session $sessionNumber of $cycleTotal · ${uiState.preferences.breakIntervalMinutes}m/${uiState.preferences.mandatoryBreakMinutes}m breaks",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.25f)
                ) {
                    Text(
                        text = if (uiState.audio.isPlaying) "${timer.mode.shortLabel} · ♪" else timer.mode.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = StudySyncUtils.formatCountdown(timer.remainingSeconds),
                    style = StudySyncTextTokens.MonoLarge,
                    color = Color.White,
                    modifier = Modifier.testTag("dashboard_timer_display")
                )
                Text(
                    text = "${timer.focusSubject.substringBefore(" ·")} · ${timer.focusTaskLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onToggleTimer,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("dashboard_focus_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (timer.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            timer.isRunning -> "Pause Session"
                            timer.hasStarted -> "Resume Focus"
                            else -> "Start Focus Session"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.25f),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("dashboard_focus_reset_btn")
                        .clickable(onClick = onResetTimer)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reset focus timer",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayTasksCard(
    tasks: List<TaskEntity>,
    pendingCount: Int,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onAddTask: () -> Unit
) {
    val colors = StudySyncTheme.colors
    StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Today's Tasks",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
                Text(
                    text = if (pendingCount == 1) "1 pending task for today" else "$pendingCount pending tasks for today",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted
                )
            }
            TextButton(onClick = onAddTask) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Task")
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (tasks.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No tasks found. Click Add Task to create one.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tasks.forEach { task ->
                    val (prioBg, prioFg) = priorityBadgeColors(task.priority)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleTask(task) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Checkbox(
                                checked = task.completed,
                                onCheckedChange = { onToggleTask(task) },
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (task.completed) colors.onSurfaceMuted else colors.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StudySyncPill(
                                        text = task.priority,
                                        containerColor = prioBg,
                                        contentColor = prioFg
                                    )
                                    Text(
                                        text = task.due,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteTask(task) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Delete ${task.title}",
                                    tint = colors.onSurfaceMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
