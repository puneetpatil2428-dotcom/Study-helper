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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.ui.StudySyncUiState
import com.example.ui.StudySyncUtils
import com.example.ui.components.StudySyncCard
import com.example.ui.components.StudySyncPill
import com.example.ui.components.StudySyncPrimaryButton
import com.example.ui.components.TaskCreateDialog
import com.example.ui.components.priorityBadgeColors
import com.example.ui.theme.StudySyncTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyTasksScreen(
    uiState: StudySyncUiState,
    onSelectCategory: (String) -> Unit,
    onSelectStatus: (String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onAddTask: (String, String, String, String, String, String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val colors = StudySyncTheme.colors
    val query = uiState.searchQuery.trim().lowercase(Locale.US)
    var showNewTaskDialog by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }

    if (showNewTaskDialog) {
        TaskCreateDialog(
            showFullFields = true,
            onSave = onAddTask,
            onDismiss = { showNewTaskDialog = false }
        )
    }

    val filteredTasks = remember(
        uiState.tasks,
        uiState.selectedTaskCategory,
        uiState.selectedTaskStatus,
        query
    ) {
        uiState.tasks.filter { task ->
            val catOk = uiState.selectedTaskCategory == "All" || task.category == uiState.selectedTaskCategory
            val statusOk = when (uiState.selectedTaskStatus) {
                "Pending" -> !task.completed
                "Completed" -> task.completed
                else -> true
            }
            val queryOk = query.isEmpty() ||
                task.title.lowercase(Locale.US).contains(query) ||
                task.subject.lowercase(Locale.US).contains(query)
            catOk && statusOk && queryOk
        }
    }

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
                            text = "My Tasks",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Categorize study, assignment, exam, and personal tasks by priority.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceMuted
                        )
                    }
                    StudySyncPrimaryButton(
                        text = "New Task",
                        icon = Icons.Outlined.Add,
                        testTag = "open_new_task_btn",
                        onClick = { showNewTaskDialog = true }
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "My Tasks",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Categorize study, assignment, exam, and personal tasks by priority.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted
                        )
                    }
                    StudySyncPrimaryButton(
                        text = "New Task",
                        icon = Icons.Outlined.Add,
                        testTag = "open_new_task_btn",
                        onClick = { showNewTaskDialog = true }
                    )
                }
            }
        }
        }

        // Category Tabs & Status Filter
        item(key = "filters") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudySyncUtils.TASK_CATEGORIES.forEach { cat ->
                    val selected = uiState.selectedTaskCategory == cat
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else colors.surface,
                        border = if (selected) null else BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .testTag("task_category_$cat")
                            .clickable { onSelectCategory(cat) }
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.size(8.dp))

            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("task_status_filter")
                        .clickable { statusMenuExpanded = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = uiState.selectedTaskStatus,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = "Filter by completion status",
                            tint = colors.onSurfaceMuted
                        )
                    }
                }
                DropdownMenu(
                    expanded = statusMenuExpanded,
                    onDismissRequest = { statusMenuExpanded = false }
                ) {
                    listOf("All Status", "Pending", "Completed").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                onSelectStatus(option)
                                statusMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }
        }

        // Task List (lazily composed items to minimize RAM on older phones)
        if (filteredTasks.isEmpty()) {
            item(key = "empty_tasks") {
                StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No tasks match the current filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            }
        } else {
            items(items = filteredTasks, key = { it.id }) { task ->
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
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = task.completed,
                                    onCheckedChange = { onToggleTask(task) },
                                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (task.completed) colors.onSurfaceMuted else colors.onSurface
                                    )
                                    if (task.description.isNotEmpty()) {
                                        Text(
                                            text = task.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceMuted
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StudySyncPill(
                                            text = task.priority,
                                            containerColor = prioBg,
                                            contentColor = prioFg
                                        )
                                        StudySyncPill(
                                            text = task.category,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = task.subject,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceMuted,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                        Text(
                                            text = "Due: ${task.due}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceMuted,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteTask(task.id) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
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
