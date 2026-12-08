package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.TaskEntity
import com.example.notifications.StudySyncNotificationHelper
import com.example.ui.StudySyncUtils
import com.example.ui.theme.StudySyncTextTokens
import com.example.ui.theme.StudySyncTheme
import java.util.Locale
import kotlin.math.max

@Composable
fun StudySyncCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = StudySyncTheme.colors
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun StudySyncPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun StudySyncPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(44.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
fun StudySyncOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val colors = StudySyncTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(44.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, colors.outlineStrong),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
fun categoryBadgeColors(category: String): Pair<Color, Color> {
    val colors = StudySyncTheme.colors
    return when (category) {
        "Computer Science", "Study" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        "Mathematics", "Assignment" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        "Biology" -> colors.successTint to colors.successText
        "Writing", "Examination" -> colors.warningTint to colors.warningText
        else -> colors.surfaceSubtle to colors.onSurface
    }
}

@Composable
fun categoryDotColor(category: String): Color {
    val colors = StudySyncTheme.colors
    return when (category) {
        "Computer Science" -> colors.primaryAccent
        "Mathematics" -> colors.secondaryAccent
        "Biology" -> colors.success
        else -> colors.warning
    }
}

@Composable
fun priorityBadgeColors(priority: String): Pair<Color, Color> {
    val colors = StudySyncTheme.colors
    return when (priority) {
        "High" -> colors.dangerTint to colors.dangerText
        "Medium" -> colors.warningTint to colors.warningText
        else -> colors.surfaceSubtle to colors.onSurface
    }
}

@Composable
fun WeeklyBarChart(
    hoursByDay: List<Float>,
    highlightedIndex: Int = 1,
    chartHeightDp: Int = 156,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    val days = StudySyncUtils.DAYS_OF_WEEK
    val maxHours = max(4f, hoursByDay.maxOrNull() ?: 4f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(chartHeightDp.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEachIndexed { index, day ->
            val value = hoursByDay.getOrElse(index) { 0f }
            val fraction = (value / maxHours).coerceIn(0.06f, 1f)
            val isToday = index == highlightedIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = String.format(Locale.US, "%.1fh", value),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.onSurfaceMuted,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .widthIn(max = 38.dp)
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceSubtle),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (value > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(fraction)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(
                                    if (isToday) {
                                        Brush.verticalGradient(
                                            listOf(colors.secondaryAccent, colors.primaryAccent)
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.colorScheme.primaryContainer
                                            )
                                        )
                                    }
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isToday) MaterialTheme.colorScheme.primary else colors.onSurfaceMuted
                )
            }
        }
    }
}

@Composable
fun NotificationsDialog(
    urgentTasks: List<TaskEntity>,
    focusSessionsCompleted: Int,
    longBreakAfter: Int,
    onDismiss: () -> Unit
) {
    val colors = StudySyncTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Reminders",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close reminders",
                            tint = colors.onSurfaceMuted
                        )
                    }
                }
                HorizontalDivider(color = colors.outline)
                val firstUrgent = urgentTasks.firstOrNull { !it.completed && it.priority == "High" }
                if (firstUrgent != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceSubtle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "${firstUrgent.title} (${firstUrgent.due})",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${firstUrgent.priority} priority · ${firstUrgent.subject}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceMuted
                            )
                        }
                    }
                }
                val remainingForBreak = (longBreakAfter - (focusSessionsCompleted % longBreakAfter)).let {
                    if (it == 0) longBreakAfter else it
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "$focusSessionsCompleted focus sessions completed this week",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$remainingForBreak more for long break milestone",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceMuted
                        )
                    }
                }
                val context = LocalContext.current
                val hasNotifPerm = StudySyncNotificationHelper.hasNotificationPermission(context)
                StudySyncPrimaryButton(
                    text = if (hasNotifPerm) "Send Pop-Up to Phone Screen" else "Enable Phone Pop-Up Alerts",
                    icon = Icons.Outlined.NotificationsActive,
                    testTag = "dialog_send_popup_notification_btn",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (hasNotifPerm) {
                            val reminderTitle = firstUrgent?.let { "Study Reminder: ${it.title}" }
                                ?: "StudySync Focus Reminder"
                            val reminderBody = firstUrgent?.let {
                                "${it.priority} priority (${it.subject}) · Due ${it.due}. Stay focused!"
                            } ?: "$focusSessionsCompleted focus sessions completed this week — keep your streak going!"
                            StudySyncNotificationHelper.showHeadsUpNotification(
                                context = context,
                                title = reminderTitle,
                                body = reminderBody,
                                channelId = StudySyncNotificationHelper.CHANNEL_STUDY_REMINDERS,
                                notificationId = 2099
                            )
                        } else {
                            StudySyncNotificationHelper.openNotificationSettings(context)
                        }
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
fun GradientProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    heightDp: Int = 8
) {
    val colors = StudySyncTheme.colors
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(CircleShape)
            .background(colors.surfaceSubtle)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(colors.primaryAccent, colors.secondaryAccent)
                        )
                    )
            )
        }
    }
}

@Composable
fun MonoMetricText(
    text: String,
    color: Color = StudySyncTheme.colors.onSurface,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = StudySyncTextTokens.MonoLarge,
        color = color,
        modifier = modifier
    )
}
