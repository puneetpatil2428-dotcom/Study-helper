package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.local.SmartGoalEntity
import com.example.ui.StudySyncUiState
import com.example.ui.components.AddSmartGoalDialog
import com.example.ui.components.GradientProgressBar
import com.example.ui.components.StudySyncCard
import com.example.ui.components.StudySyncPill
import com.example.ui.components.StudySyncPrimaryButton
import com.example.ui.theme.StudySyncTheme
import kotlin.math.roundToInt

@Composable
fun SmartGoalsScreen(
    uiState: StudySyncUiState,
    onAddGoal: (String, Int, String, String) -> Unit,
    onAdjustProgress: (SmartGoalEntity, Int) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    val colors = StudySyncTheme.colors
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddSmartGoalDialog(
            onSave = onAddGoal,
            onDismiss = { showAddDialog = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val twoCol = maxWidth >= 760.dp
        val wideHeader = maxWidth >= 600.dp
        val goalPairs = remember(uiState.smartGoals, twoCol) {
            if (twoCol) uiState.smartGoals.chunked(2) else emptyList()
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header") {
                if (wideHeader) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "SMART Goals",
                                style = MaterialTheme.typography.headlineLarge,
                                color = colors.onSurface
                            )
                            Text(
                                text = "Set Specific, Measurable, Achievable, Relevant, and Time-bound academic goals.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurfaceMuted
                            )
                        }
                        StudySyncPrimaryButton(
                            text = "New SMART Goal",
                            icon = Icons.Outlined.Add,
                            testTag = "add_goal_btn",
                            onClick = { showAddDialog = true }
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "SMART Goals",
                                style = MaterialTheme.typography.headlineLarge,
                                color = colors.onSurface
                            )
                            Text(
                                text = "Set Specific, Measurable, Achievable, Relevant, and Time-bound academic goals.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceMuted
                            )
                        }
                        StudySyncPrimaryButton(
                            text = "New SMART Goal",
                            icon = Icons.Outlined.Add,
                            testTag = "add_goal_btn",
                            onClick = { showAddDialog = true }
                        )
                    }
                }
            }

            if (uiState.smartGoals.isEmpty()) {
                item(key = "empty_goals") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No SMART goals yet. Tap New SMART Goal to create an academic target.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else if (twoCol) {
                items(items = goalPairs, key = { pair -> pair.first().id }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        pair.forEach { goal ->
                            SmartGoalCard(
                                goal = goal,
                                onAdjust = { delta -> onAdjustProgress(goal, delta) },
                                onDelete = { onDeleteGoal(goal.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(items = uiState.smartGoals, key = { it.id }) { goal ->
                    SmartGoalCard(
                        goal = goal,
                        onAdjust = { delta -> onAdjustProgress(goal, delta) },
                        onDelete = { onDeleteGoal(goal.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartGoalCard(
    goal: SmartGoalEntity,
    onAdjust: (Int) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    val ratio = if (goal.targetUnits > 0) goal.currentProgress.toFloat() / goal.targetUnits.toFloat() else 0f
    val pct = (ratio * 100f).roundToInt().coerceIn(0, 100)

    StudySyncCard(modifier = modifier, contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudySyncPill(
                        text = goal.subject,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Due ${goal.targetDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceMuted
                    )
                }
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                Text(
                    text = goal.why,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${goal.currentProgress} / ${goal.targetUnits}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.onSurface
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                GradientProgressBar(progress = pct / 100f, heightDp = 10)
            }

            HorizontalDivider(color = colors.outline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onAdjust(-1) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, colors.outlineStrong),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("goal_dec_${goal.id}")
                    ) {
                        Text("-1", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                    }
                    Button(
                        onClick = { onAdjust(1) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("goal_inc_${goal.id}")
                    ) {
                        Text("+1 Progress", style = MaterialTheme.typography.labelMedium)
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete ${goal.title}",
                        tint = colors.onSurfaceMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
