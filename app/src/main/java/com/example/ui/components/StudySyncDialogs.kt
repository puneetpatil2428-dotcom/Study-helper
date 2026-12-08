package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.StudyBlockEntity
import com.example.ui.StudySyncUtils
import com.example.ui.theme.StudySyncTextTokens
import com.example.ui.theme.StudySyncTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun StudySessionDialog(
    initialBlock: StudyBlockEntity?,
    defaultDay: String,
    showDaySelector: Boolean,
    onValidateConflict: (editId: String?, day: String, start: String, end: String) -> String?,
    onSave: (editId: String?, title: String, description: String, day: String, start: String, end: String, category: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudySyncTheme.colors
    var title by remember { mutableStateOf(initialBlock?.title ?: "") }
    var description by remember { mutableStateOf(initialBlock?.description ?: "") }
    var day by remember { mutableStateOf(initialBlock?.day ?: defaultDay) }
    var startTime by remember { mutableStateOf(initialBlock?.startTime ?: "14:00") }
    var endTime by remember { mutableStateOf(initialBlock?.endTime ?: "15:30") }
    var category by remember { mutableStateOf(initialBlock?.category ?: "Computer Science") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }

    if (pickingStartTime) {
        TimePickerModal(
            initialTime = startTime,
            onConfirm = { picked ->
                startTime = picked
                errorMessage = null
                pickingStartTime = false
            },
            onDismiss = { pickingStartTime = false }
        )
    }

    if (pickingEndTime) {
        TimePickerModal(
            initialTime = endTime,
            onConfirm = { picked ->
                endTime = picked
                errorMessage = null
                pickingEndTime = false
            },
            onDismiss = { pickingEndTime = false }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialBlock != null) "Edit Study Session" else "Add Study Block",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close dialog",
                            tint = colors.onSurfaceMuted
                        )
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.dangerTint,
                        border = BorderStroke(1.dp, colors.danger)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = colors.dangerText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.dangerText
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    label = { Text("Subject or topic") },
                    placeholder = { Text("e.g., CS 301: Graph Algorithms") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_title_input")
                )

                if (showDaySelector) {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description (optional)") },
                        placeholder = { Text("Chapters, problem sets, or goals") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Day",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudySyncUtils.DAYS_OF_WEEK.forEach { d ->
                                FilterChip(
                                    selected = day == d,
                                    onClick = {
                                        day = d
                                        errorMessage = null
                                    },
                                    label = { Text(d) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimeSelectorField(
                        label = "Start time",
                        hhmm = startTime,
                        onClick = { pickingStartTime = true },
                        modifier = Modifier.weight(1f)
                    )
                    TimeSelectorField(
                        label = "End time",
                        hhmm = endTime,
                        onClick = { pickingEndTime = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudySyncUtils.SUBJECT_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudySyncOutlinedButton(
                        text = "Cancel",
                        onClick = onDismiss
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    StudySyncPrimaryButton(
                        text = "Save Block",
                        testTag = "save_session_button",
                        onClick = {
                            if (title.trim().isEmpty()) {
                                errorMessage = "Please enter a topic or activity name."
                                return@StudySyncPrimaryButton
                            }
                            val conflict = onValidateConflict(initialBlock?.id, day, startTime, endTime)
                            if (conflict != null) {
                                errorMessage = conflict
                                return@StudySyncPrimaryButton
                            }
                            onSave(initialBlock?.id, title, description, day, startTime, endTime, category)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeSelectorField(
    label: String,
    hhmm: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurface
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineStrong),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = StudySyncUtils.formatTime12(hhmm),
                    style = StudySyncTextTokens.MonoMedium,
                    color = colors.onSurface
                )
                Icon(
                    imageVector = Icons.Outlined.AccessTime,
                    contentDescription = "Select $label",
                    tint = colors.onSurfaceMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerModal(
    initialTime: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val parts = initialTime.split(":")
    val initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 14
    val initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val pickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val formatted = String.format(Locale.US, "%02d:%02d", pickerState.hour, pickerState.minute)
                onConfirm(formatted)
            }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        text = {
            TimePicker(state = pickerState)
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskCreateDialog(
    showFullFields: Boolean,
    onSave: (title: String, desc: String, category: String, subject: String, priority: String, due: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudySyncTheme.colors
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Study") }
    var subject by remember { mutableStateOf("CS 301") }
    var priority by remember { mutableStateOf("Medium") }
    var due by remember { mutableStateOf(if (showFullFields) "Dec 10, 5:00 PM" else "Today, 8:00 PM") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showFullFields) "Create Task" else "Add New Task",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close dialog",
                            tint = colors.onSurfaceMuted
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.dangerText
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMsg = null
                    },
                    label = { Text("Task name") },
                    placeholder = { Text("e.g., Read Chapter 7 on Neural Nets") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )

                if (showFullFields) {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description") },
                        placeholder = { Text("Optional notes or checklist") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Study", "Assignment", "Examination", "Personal").forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Priority",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudySyncUtils.TASK_PRIORITIES.forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = due,
                    onValueChange = { due = it },
                    label = { Text("Due") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    StudySyncOutlinedButton(text = "Cancel", onClick = onDismiss)
                    Spacer(modifier = Modifier.size(8.dp))
                    StudySyncPrimaryButton(
                        text = if (showFullFields) "Save Task" else "Add Task",
                        testTag = "save_task_button",
                        onClick = {
                            if (title.trim().isEmpty()) {
                                errorMsg = "Please enter a task title."
                                return@StudySyncPrimaryButton
                            }
                            onSave(title, desc, category, subject, priority, due)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AddAssignmentDialog(
    onSave: (title: String, course: String, weight: String, due: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudySyncTheme.colors
    var title by remember { mutableStateOf("") }
    var course by remember { mutableStateOf("BIO 115") }
    var weight by remember { mutableStateOf("15%") }
    var due by remember { mutableStateOf("Dec 14, 11:59 PM") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add Assignment", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close dialog", tint = colors.onSurfaceMuted)
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.dangerText)
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Assignment title") },
                    placeholder = { Text("e.g., Lab Report 4: Enzyme Kinetics") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assignment_title_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = course,
                        onValueChange = { course = it },
                        label = { Text("Course") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Grade Weight") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = due,
                    onValueChange = { due = it },
                    label = { Text("Due Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    StudySyncOutlinedButton(text = "Cancel", onClick = onDismiss)
                    Spacer(modifier = Modifier.size(8.dp))
                    StudySyncPrimaryButton(
                        text = "Save Assignment",
                        testTag = "save_assignment_button",
                        onClick = {
                            if (title.trim().isEmpty()) {
                                errorMsg = "Please enter an assignment title."
                                return@StudySyncPrimaryButton
                            }
                            onSave(title, course, weight, due)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AddSmartGoalDialog(
    onSave: (title: String, targetUnits: Int, targetDate: String, why: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudySyncTheme.colors
    var title by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("12") }
    var targetDate by remember { mutableStateOf("Dec 18, 2026") }
    var why by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("New SMART Goal", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close dialog", tint = colors.onSurfaceMuted)
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.dangerText)
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Specific Goal") },
                    placeholder = { Text("e.g., Complete 12 Algorithms Practice Sets") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_title_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Target Units") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetDate,
                        onValueChange = { targetDate = it },
                        label = { Text("Target Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = why,
                    onValueChange = { why = it },
                    label = { Text("Relevance / Why it matters") },
                    placeholder = { Text("Prepare for CS 301 final exam") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    StudySyncOutlinedButton(text = "Cancel", onClick = onDismiss)
                    Spacer(modifier = Modifier.size(8.dp))
                    StudySyncPrimaryButton(
                        text = "Create Goal",
                        testTag = "save_goal_button",
                        onClick = {
                            if (title.trim().isEmpty()) {
                                errorMsg = "Please enter a specific goal."
                                return@StudySyncPrimaryButton
                            }
                            val target = targetText.toIntOrNull()?.coerceAtLeast(1) ?: 10
                            onSave(title, target, targetDate, why)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}
