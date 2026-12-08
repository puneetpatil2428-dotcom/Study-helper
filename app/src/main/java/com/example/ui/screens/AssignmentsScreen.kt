package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AssignmentEntity
import com.example.ui.StudySyncUiState
import com.example.ui.components.AddAssignmentDialog
import com.example.ui.components.StudySyncCard
import com.example.ui.components.StudySyncPill
import com.example.ui.components.StudySyncPrimaryButton
import com.example.ui.theme.StudySyncTextTokens
import com.example.ui.theme.StudySyncTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignmentsScreen(
    uiState: StudySyncUiState,
    onAddAssignment: (String, String, String, String) -> Unit,
    onCycleStatus: (AssignmentEntity) -> Unit,
    onDeleteAssignment: (String) -> Unit
) {
    val colors = StudySyncTheme.colors
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddAssignmentDialog(
            onSave = onAddAssignment,
            onDismiss = { showAddDialog = false }
        )
    }

    val dueWeekCount = uiState.assignments.count { it.status != "Submitted" }
    val inProgressCount = uiState.assignments.count { it.status == "In Progress" }
    val submittedCount = uiState.assignments.count { it.status == "Submitted" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item(key = "header") {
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
                            text = "Assignments",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Track upcoming coursework deadlines, grade weights, and submission status.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceMuted
                        )
                    }
                    StudySyncPrimaryButton(
                        text = "Add Assignment",
                        icon = Icons.Outlined.Add,
                        testTag = "add_assignment_btn",
                        onClick = { showAddDialog = true }
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Assignments",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Track upcoming coursework deadlines, grade weights, and submission status.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted
                        )
                    }
                    StudySyncPrimaryButton(
                        text = "Add Assignment",
                        icon = Icons.Outlined.Add,
                        testTag = "add_assignment_btn",
                        onClick = { showAddDialog = true }
                    )
                }
            }
        }
        }

        // Summary Row (3 cards)
        item(key = "summary") {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val threeCol = maxWidth >= 560.dp
            if (threeCol) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AssignmentSummaryCard(
                        label = "Due This Week",
                        count = dueWeekCount,
                        icon = Icons.Outlined.Schedule,
                        iconBg = colors.warningTint,
                        iconFg = colors.warningText,
                        modifier = Modifier.weight(1f)
                    )
                    AssignmentSummaryCard(
                        label = "In Progress",
                        count = inProgressCount,
                        icon = Icons.Outlined.PendingActions,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    AssignmentSummaryCard(
                        label = "Submitted",
                        count = submittedCount,
                        icon = Icons.Outlined.TaskAlt,
                        iconBg = colors.successTint,
                        iconFg = colors.successText,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AssignmentSummaryCard(
                        label = "Due This Week",
                        count = dueWeekCount,
                        icon = Icons.Outlined.Schedule,
                        iconBg = colors.warningTint,
                        iconFg = colors.warningText,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AssignmentSummaryCard(
                        label = "In Progress",
                        count = inProgressCount,
                        icon = Icons.Outlined.PendingActions,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AssignmentSummaryCard(
                        label = "Submitted",
                        count = submittedCount,
                        icon = Icons.Outlined.TaskAlt,
                        iconBg = colors.successTint,
                        iconFg = colors.successText,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        }

        // Assignments List (lazily composed items)
        if (uiState.assignments.isEmpty()) {
            item(key = "empty_assignments") {
                StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No assignments yet. Tap Add Assignment to track upcoming coursework.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }
        } else {
            items(items = uiState.assignments, key = { it.id }) { item ->
                val (statusBg, statusFg) = when (item.status) {
                    "Submitted" -> colors.successTint to colors.successText
                    "In Progress" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                    else -> colors.warningTint to colors.warningText
                }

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
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        StudySyncPill(
                                            text = item.course,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "Weight: ${item.weight}",
                                            style = StudySyncTextTokens.MonoMedium,
                                            color = colors.onSurfaceMuted,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                    }
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = "Due: ${item.due}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = statusBg,
                                        modifier = Modifier
                                            .testTag("assignment_status_${item.id}")
                                            .clickable { onCycleStatus(item) }
                                    ) {
                                        Text(
                                            text = item.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusFg,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteAssignment(item.id) },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete ${item.title}",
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
private fun AssignmentSummaryCard(
    label: String,
    count: Int,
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
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceMuted
                )
                Text(
                    text = count.toString(),
                    style = StudySyncTextTokens.DisplayLarge,
                    color = colors.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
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
    }
}
