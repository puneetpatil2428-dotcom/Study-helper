package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.StudyBlockEntity
import com.example.ui.StudySyncUiState
import com.example.ui.StudySyncUtils
import com.example.ui.components.StudySessionDialog
import com.example.ui.components.StudySyncCard
import com.example.ui.components.StudySyncPill
import com.example.ui.components.StudySyncPrimaryButton
import com.example.ui.components.categoryBadgeColors
import com.example.ui.theme.StudySyncTextTokens
import com.example.ui.theme.StudySyncTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyPlannerScreen(
    uiState: StudySyncUiState,
    onSelectDay: (String) -> Unit,
    onSetWeeklyView: (Boolean) -> Unit,
    onValidateConflict: (String?, String, String, String) -> String?,
    onSaveSession: (String?, String, String, String, String, String, String) -> Unit,
    onDeleteSession: (String) -> Unit
) {
    val colors = StudySyncTheme.colors
    val query = uiState.searchQuery.trim().lowercase(Locale.US)
    var showModal by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<StudyBlockEntity?>(null) }

    if (showModal) {
        StudySessionDialog(
            initialBlock = editingSession,
            defaultDay = uiState.selectedPlannerDay,
            showDaySelector = true,
            onValidateConflict = onValidateConflict,
            onSave = onSaveSession,
            onDismiss = {
                showModal = false
                editingSession = null
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Page Header
        item(key = "planner_header") {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 680.dp
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Study Planner",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Organize daily study blocks and weekly timetables with conflict alerts.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceMuted
                        )
                    }
                    PlannerControlsRow(
                        isWeekly = uiState.isWeeklyPlannerView,
                        onSetWeekly = onSetWeeklyView,
                        onAddSession = {
                            editingSession = null
                            showModal = true
                        }
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Study Planner",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Organize daily study blocks and weekly timetables with conflict alerts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted
                        )
                    }
                    PlannerControlsRow(
                        isWeekly = uiState.isWeeklyPlannerView,
                        onSetWeekly = onSetWeeklyView,
                        onAddSession = {
                            editingSession = null
                            showModal = true
                        }
                    )
                }
            }
        }
        }

        // Subject Color Key
        item(key = "subject_key") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudySyncUtils.SUBJECT_CATEGORIES.forEach { subj ->
                val (bg, fg) = categoryBadgeColors(subj)
                StudySyncPill(text = subj, containerColor = bg, contentColor = fg)
            }
        }
        }

        if (!uiState.isWeeklyPlannerView) {
            // Daily Timetable
            item(key = "daily_timetable") {
            StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Daily Timetable",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Select a day to review or adjust scheduled study blocks",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceMuted
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudySyncUtils.DAYS_OF_WEEK.forEach { day ->
                            val selected = day == uiState.selectedPlannerDay
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else colors.surfaceSubtle,
                                modifier = Modifier
                                    .testTag("planner_day_$day")
                                    .clickable { onSelectDay(day) }
                            ) {
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    val dailyItems = remember(uiState.studyBlocks, uiState.selectedPlannerDay, query) {
                        uiState.studyBlocks
                            .filter { it.day == uiState.selectedPlannerDay }
                            .filter {
                                query.isEmpty() ||
                                    it.title.lowercase(Locale.US).contains(query) ||
                                    it.category.lowercase(Locale.US).contains(query)
                            }
                            .sortedBy { it.startTime }
                    }

                    if (dailyItems.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No study sessions scheduled for ${uiState.selectedPlannerDay}. Tap Add Study Session to plan one.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceMuted,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            dailyItems.forEach { session ->
                                val (bg, fg) = categoryBadgeColors(session.category)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, colors.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "${StudySyncUtils.formatTime12(session.startTime)} – ${StudySyncUtils.formatTime12(session.endTime)}",
                                                    style = StudySyncTextTokens.MonoMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                StudySyncPill(text = session.category, containerColor = bg, contentColor = fg)
                                            }
                                            Text(
                                                text = session.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = session.description.ifEmpty { "Focused study block" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceMuted
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(
                                                onClick = {
                                                    editingSession = session
                                                    showModal = true
                                                },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "Edit session",
                                                    tint = colors.onSurfaceMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteSession(session.id) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Delete,
                                                    contentDescription = "Delete session",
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
            }
            }
        } else {
            // Weekly Overview (Dec 7 - Dec 13)
            item(key = "weekly_overview") {
            StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Weekly Overview (Dec 7 – Dec 13)",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Compare study load across all seven days",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceMuted
                        )
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val cols = when {
                            maxWidth >= 900.dp -> 4
                            maxWidth >= 560.dp -> 2
                            else -> 1
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            StudySyncUtils.DAYS_OF_WEEK.chunked(cols).forEach { rowDays ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowDays.forEach { day ->
                                        val isToday = day == StudySyncUtils.todayShortDayName()
                                        val dayItems = uiState.studyBlocks
                                            .filter { it.day == day }
                                            .filter {
                                                query.isEmpty() ||
                                                    it.title.lowercase(Locale.US).contains(query) ||
                                                    it.category.lowercase(Locale.US).contains(query)
                                            }
                                            .sortedBy { it.startTime }

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isToday) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                            } else {
                                                colors.surfaceSubtle.copy(alpha = 0.6f)
                                            },
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (isToday) colors.primaryAccent else colors.outline
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    onSelectDay(day)
                                                    onSetWeeklyView(false)
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = day,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = colors.onSurface
                                                    )
                                                    Text(
                                                        text = "${dayItems.size} blocks",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.onSurfaceMuted
                                                    )
                                                }
                                                if (dayItems.isEmpty()) {
                                                    Text(
                                                        text = "Open day",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.onSurfaceMuted,
                                                        modifier = Modifier.padding(vertical = 6.dp)
                                                    )
                                                } else {
                                                    dayItems.forEach { session ->
                                                        val (bg, fg) = categoryBadgeColors(session.category)
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = colors.surface,
                                                            border = BorderStroke(1.dp, colors.outline),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.padding(10.dp),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Text(
                                                                    text = StudySyncUtils.formatTime12(session.startTime),
                                                                    style = StudySyncTextTokens.MonoMedium,
                                                                    color = colors.onSurfaceMuted
                                                                )
                                                                Text(
                                                                    text = session.title,
                                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                                    color = colors.onSurface
                                                                )
                                                                StudySyncPill(
                                                                    text = session.category,
                                                                    containerColor = bg,
                                                                    contentColor = fg
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    repeat(cols - rowDays.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlannerControlsRow(
    isWeekly: Boolean,
    onSetWeekly: (Boolean) -> Unit,
    onAddSession: () -> Unit
) {
    val colors = StudySyncTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceSubtle,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (!isWeekly) colors.surface else colors.surfaceSubtle,
                    shadowElevation = if (!isWeekly) 1.dp else 0.dp,
                    modifier = Modifier
                        .testTag("planner_daily_tab")
                        .clickable { onSetWeekly(false) }
                ) {
                    Text(
                        text = "Daily",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!isWeekly) colors.onSurface else colors.onSurfaceMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isWeekly) colors.surface else colors.surfaceSubtle,
                    shadowElevation = if (isWeekly) 1.dp else 0.dp,
                    modifier = Modifier
                        .testTag("planner_weekly_tab")
                        .clickable { onSetWeekly(true) }
                ) {
                    Text(
                        text = "Weekly",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isWeekly) colors.onSurface else colors.onSurfaceMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        StudySyncPrimaryButton(
            text = "Add Study Session",
            icon = Icons.Outlined.Add,
            testTag = "add_study_session_btn",
            onClick = onAddSession
        )
    }
}
