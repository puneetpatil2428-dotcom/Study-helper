package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.FocusSoundTrack
import com.example.blocker.FocusBlockerPrefs
import com.example.ui.FocusAudioUiState
import com.example.ui.StudySyncUiState
import com.example.ui.StudySyncUtils
import com.example.ui.TimerMode
import com.example.ui.components.GradientProgressBar
import com.example.ui.components.StudySyncCard
import com.example.ui.components.StudySyncOutlinedButton
import com.example.ui.components.StudySyncPill
import com.example.ui.components.StudySyncPrimaryButton
import com.example.ui.theme.StudySyncTextTokens
import com.example.ui.theme.StudySyncTheme
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusModeScreen(
    uiState: StudySyncUiState,
    onSwitchMode: (TimerMode) -> Unit,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onStartBreakFromBanner: () -> Unit,
    onToggleDistractionFree: () -> Unit,
    onSelectSubject: (String) -> Unit,
    onTaskLabelChange: (String) -> Unit,
    onAdjustFocusMinutes: (Int) -> Unit,
    onUpdateBreakCadence: (intervalMinutes: Int, breakMinutes: Int, enforceAutoBreaks: Boolean) -> Unit,
    onUpdateAdaptiveLeveling: (Boolean) -> Unit,
    onTriggerEmergencyPause: (String) -> Unit,
    onResumeFromEmergencyPause: () -> Unit,
    onResumeAfterMandatoryBreak: () -> Unit,
    onSelectAudioTrack: (FocusSoundTrack) -> Unit,
    onToggleAudioPlayback: () -> Unit,
    onSetAudioVolume: (Float) -> Unit,
    onOpenLevelingSystem: () -> Unit
) {
    val context = LocalContext.current
    val colors = StudySyncTheme.colors
    val timer = uiState.timer
    val prefs = uiState.preferences

    var subjectMenuOpen by remember { mutableStateOf(false) }
    var showEmergencyDialog by remember { mutableStateOf(false) }
    var selectedEmergencyReason by remember { mutableStateOf("Urgent call / family") }

    val subjectOptions = listOf(
        "General Study",
        "Computer Science",
        "Mathematics",
        "Biology",
        "Writing"
    )

    val rawProgress = if (timer.totalSecondsForMode > 0) {
        (timer.totalSecondsForMode - timer.remainingSeconds).toFloat() / timer.totalSecondsForMode.toFloat()
    } else 0f
    val animatedProgress by animateFloatAsState(targetValue = rawProgress.coerceIn(0f, 1f), label = "timerRing")

    if (showEmergencyDialog) {
        val reasons = listOf(
            "Urgent call / family",
            "Health or restroom break",
            "Important message",
            "Other emergency"
        )
        AlertDialog(
            onDismissRequest = { showEmergencyDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Emergency, contentDescription = null, tint = colors.warningText)
                    Text("Emergency Pause")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pauses your focus timer and temporarily lifts app blocking for ${prefs.emergencyPauseDurationMinutes} minutes so you can handle an emergency.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceMuted
                    )
                    reasons.forEach { reason ->
                        val selected = selectedEmergencyReason == reason
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) colors.warningTint else colors.surfaceSubtle,
                            border = BorderStroke(1.dp, if (selected) colors.warningText else colors.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedEmergencyReason = reason }
                        ) {
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.warningText else colors.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEmergencyDialog = false
                        onTriggerEmergencyPause(selectedEmergencyReason)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.warningText),
                    modifier = Modifier.testTag("confirm_emergency_pause_btn")
                ) {
                    Text("Activate ${prefs.emergencyPauseDurationMinutes}m Pause")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyDialog = false }) {
                    Text("Stay Focused")
                }
            }
        )
    }

    val strictLockActive = timer.mode == TimerMode.FOCUS &&
        timer.isRunning &&
        prefs.blockerMasterEnabled &&
        prefs.blockerStrictness == "strict"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Action Row (App Blocker Shield Status + Distraction-Free)
        item(key = "top_bar") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 980.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (prefs.blockerMasterEnabled) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        uiState.isBlockingAppsRightNow && uiState.isAccessibilityBlockerEnabled -> colors.dangerTint
                        !uiState.isAccessibilityBlockerEnabled -> colors.warningTint
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier
                        .testTag("blocker_status_chip")
                        .clickable {
                            if (!uiState.isAccessibilityBlockerEnabled) {
                                FocusBlockerPrefs.openAccessibilitySettings(context)
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.isAccessibilityBlockerEnabled) Icons.Outlined.Block else Icons.Outlined.Security,
                            contentDescription = null,
                            tint = when {
                                uiState.isBlockingAppsRightNow && uiState.isAccessibilityBlockerEnabled -> colors.dangerText
                                !uiState.isAccessibilityBlockerEnabled -> colors.warningText
                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                !uiState.isAccessibilityBlockerEnabled -> "Tap to enable real app blocker"
                                uiState.isBlockingAppsRightNow -> "Blocking ${uiState.activeBlockedAppsCount} apps now"
                                timer.isEmergencyPaused -> "Blocker paused (Emergency)"
                                else -> "${uiState.activeBlockedAppsCount} apps armed"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                uiState.isBlockingAppsRightNow && uiState.isAccessibilityBlockerEnabled -> colors.dangerText
                                !uiState.isAccessibilityBlockerEnabled -> colors.warningText
                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            StudySyncOutlinedButton(
                text = if (timer.distractionFree) "Exit Focus" else "Focus View",
                icon = if (timer.distractionFree) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                testTag = "distraction_free_btn",
                onClick = onToggleDistractionFree
            )
        }
        }

        // Emergency Pause Banner
        if (timer.isEmergencyPaused) {
        item(key = "emergency_banner") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.warningTint,
                border = BorderStroke(1.dp, colors.warningText),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 980.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Emergency Pause Active · ${StudySyncUtils.formatCountdown(timer.emergencyPauseRemainingSeconds)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.warningText
                        )
                        Text(
                            text = "App blocking temporarily lifted (${timer.emergencyPauseReason ?: "Emergency"}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warningText
                        )
                    }
                    Button(
                        onClick = onResumeFromEmergencyPause,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.warningText),
                        modifier = Modifier.testTag("resume_emergency_pause_btn")
                    ) {
                        Text("Resume Now")
                    }
                }
            }
        }
        }

        // Mandatory Mid-Session Break / Hourly Refresh Banner
        if (timer.isMandatoryMidSessionBreak) {
        item(key = "mandatory_break_banner") {
            val isHourlyRefresh = timer.isHourlyRefreshPeriod
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isHourlyRefresh) colors.successTint else MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, if (isHourlyRefresh) colors.success else MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 980.dp)
                    .testTag(if (isHourlyRefresh) "hourly_refresh_banner" else "mandatory_break_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Coffee,
                            contentDescription = null,
                            tint = if (isHourlyRefresh) colors.successText else MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = if (isHourlyRefresh) {
                                    "Hourly 10m Refresh Period (#${timer.hourlyRefreshCountCompleted.coerceAtLeast(1)})"
                                } else {
                                    "Scheduled ${timer.activeBreakDurationMinutes}m Recharge Break"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isHourlyRefresh) colors.successText else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (isHourlyRefresh) {
                                    "Mandatory 10-min refresh after 1 hour of studying. Remaining ${StudySyncUtils.formatCountdown(timer.pausedFocusRemainingSeconds)} focus resumes automatically."
                                } else {
                                    "Triggered after ${prefs.breakIntervalMinutes} min of focus. Remaining study time saved."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isHourlyRefresh) colors.successText else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    if (isHourlyRefresh) {
                        StudySyncPill(
                            text = "MANDATORY",
                            containerColor = colors.success,
                            contentColor = Color.White
                        )
                    } else {
                        TextButton(
                            onClick = onResumeAfterMandatoryBreak,
                            modifier = Modifier.testTag("resume_from_mandatory_break_btn")
                        ) {
                            Text("Resume Early")
                        }
                    }
                }
            }
        }
        }

        // Session Complete + Level Up Banner
        if (timer.showCompletionBanner) {
        item(key = "completion_banner") {
            val res = timer.lastCompletionResult
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.successTint,
                border = BorderStroke(1.dp, colors.success),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 980.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colors.successText,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = if (res != null && res.leveledUp) {
                                    "Level ${res.newLevel} Reached! +${res.xpEarned} XP"
                                } else {
                                    "Focus session complete!"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.successText
                            )
                            Text(
                                text = if (res != null && prefs.adaptiveLevelingEnabled) {
                                    "Your next focus target leveled up to ${res.nextFocusMinutes} min."
                                } else {
                                    "Great work! Take a well-earned break."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.successText
                            )
                        }
                    }
                    Button(
                        onClick = onStartBreakFromBanner,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.success)
                    ) {
                        Text("Start Break")
                    }
                }
            }
        }
        }

        // Main Circular Pomodoro Card
        item(key = "pomodoro_card") {
        StudySyncCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 980.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Mode Tabs
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.outline)
                ) {
                    FlowRow(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val modes = listOf(
                            TimerMode.FOCUS to "Focus (${prefs.focusMinutes}m)",
                            TimerMode.SHORT_BREAK to "Short Break (${prefs.mandatoryBreakMinutes}m)",
                            TimerMode.LONG_BREAK to "Long Break (${prefs.longBreakMinutes}m)"
                        )
                        modes.forEach { (modeItem, label) ->
                            val active = timer.mode == modeItem
                            Surface(
                                shape = CircleShape,
                                color = if (active) MaterialTheme.colorScheme.primary else colors.surfaceSubtle,
                                modifier = Modifier
                                    .testTag("timer_mode_${modeItem.name}")
                                    .clickable(enabled = !timer.isRunning) { onSwitchMode(modeItem) }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Circular Countdown Ring
                Box(
                    modifier = Modifier.size(230.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = colors.outline
                    val ringColor = when {
                        timer.isEmergencyPaused -> colors.warningText
                        timer.mode != TimerMode.FOCUS -> colors.success
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val strokeWidthPx = with(LocalDensity.current) { 14.dp.toPx() }
                    val ringStroke = remember(strokeWidthPx) {
                        Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = ringStroke
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * (1f - animatedProgress),
                            useCenter = false,
                            style = ringStroke
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Text(
                            text = when {
                                timer.isEmergencyPaused -> "EMERGENCY PAUSE"
                                timer.isHourlyRefreshPeriod -> "REFRESH PERIOD"
                                else -> timer.mode.label.uppercase(Locale.US)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ringColor
                        )
                        Text(
                            text = StudySyncUtils.formatCountdown(timer.remainingSeconds),
                            style = StudySyncTextTokens.MonoLarge,
                            color = colors.onSurface,
                            modifier = Modifier.testTag("pomodoro_timer_display")
                        )
                        val activeFocusMins = (timer.totalSecondsForMode / 60).coerceAtLeast(prefs.focusMinutes)
                        val hourlyRefreshCount = StudySyncUtils.hourlyRefreshCountForMinutes(activeFocusMins)
                        when {
                            timer.isHourlyRefreshPeriod -> {
                                Text(
                                    text = "10m hourly refresh · Auto-resumes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.successText,
                                    textAlign = TextAlign.Center
                                )
                            }
                            timer.mode == TimerMode.FOCUS && hourlyRefreshCount > 0 -> {
                                val secUntilRefresh = (StudySyncUtils.HOURLY_REFRESH_THRESHOLD_MINUTES * 60 - timer.focusSecondsSinceHourlyRefresh).coerceAtLeast(0)
                                Text(
                                    text = if (timer.hasStarted) {
                                        "10m refresh in ${StudySyncUtils.formatCountdown(secUntilRefresh)}"
                                    } else {
                                        "Includes ${hourlyRefreshCount}× 10m hourly refresh"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.successText,
                                    textAlign = TextAlign.Center
                                )
                            }
                            timer.mode == TimerMode.FOCUS && prefs.enforceAutoBreaks && prefs.focusMinutes > prefs.breakIntervalMinutes -> {
                                val secUntilBreak = (prefs.breakIntervalMinutes * 60 - timer.focusSecondsSinceLastBreak).coerceAtLeast(0)
                                Text(
                                    text = "Next ${prefs.mandatoryBreakMinutes}m break in ${StudySyncUtils.formatCountdown(secUntilBreak)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                            else -> {
                                Text(
                                    text = if (timer.mode == TimerMode.FOCUS) {
                                        "Lv ${prefs.level} · +${prefs.levelIncrementMinutes}m after win"
                                    } else {
                                        "Step away and recharge."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Quick Focus Duration Adjuster (visible whenever Focus timer is idle)
                if (timer.mode == TimerMode.FOCUS && !timer.isRunning && !timer.isEmergencyPaused) {
                    val maxAdjustable = maxOf(120, prefs.levelingCapMinutes, prefs.focusMinutes).coerceAtMost(360)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onAdjustFocusMinutes((prefs.focusMinutes - 5).coerceAtLeast(5)) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("focus_minus_5_btn")
                            ) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Decrease 5 minutes", modifier = Modifier.size(16.dp))
                                Text("5m")
                            }
                            Text(
                                text = "${prefs.focusMinutes} min session",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface
                            )
                            OutlinedButton(
                                onClick = { onAdjustFocusMinutes((prefs.focusMinutes + 5).coerceAtMost(maxAdjustable)) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("focus_plus_5_btn")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Increase 5 minutes", modifier = Modifier.size(16.dp))
                                Text("5m")
                            }
                        }

                        Slider(
                            value = prefs.focusMinutes.toFloat().coerceIn(5f, maxAdjustable.toFloat()),
                            onValueChange = { onAdjustFocusMinutes((it / 5f).roundToInt() * 5) },
                            valueRange = 5f..maxAdjustable.toFloat(),
                            steps = ((maxAdjustable - 5) / 5 - 1).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                                .testTag("focus_duration_slider")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(15, 25, 30, 45, 60, 90, 120).forEach { preset ->
                                val selected = prefs.focusMinutes == preset
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else colors.surfaceSubtle,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else colors.outline
                                    ),
                                    modifier = Modifier
                                        .testTag("focus_preset_${preset}m")
                                        .clickable { onAdjustFocusMinutes(preset) }
                                ) {
                                    Text(
                                        text = "${preset}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        val plannedRefreshes = StudySyncUtils.hourlyRefreshCountForMinutes(prefs.focusMinutes)
                        if (plannedRefreshes > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.successTint,
                                border = BorderStroke(1.dp, colors.success),
                                modifier = Modifier.testTag("hourly_refresh_schedule_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Coffee,
                                        contentDescription = null,
                                        tint = colors.successText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Session exceeds 1 hr · Includes $plannedRefreshes × 10 min refresh ${if (plannedRefreshes == 1) "period" else "periods"} (every 60 min)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.successText
                                    )
                                }
                            }
                        }
                    }
                }

                // Controls (Start/Pause + Emergency Pause + Reset + Skip)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (timer.isHourlyRefreshPeriod) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.successTint,
                            border = BorderStroke(1.dp, colors.success)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Coffee,
                                    contentDescription = null,
                                    tint = colors.successText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "10m Refresh Active · Auto-Resumes",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.successText
                                )
                            }
                        }
                    } else if (strictLockActive) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.dangerTint,
                            border = BorderStroke(1.dp, colors.danger)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = colors.dangerText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Strict Focus Locked",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.dangerText
                                )
                            }
                        }
                    } else {
                        StudySyncPrimaryButton(
                            text = when {
                                timer.isEmergencyPaused -> "Resume Focus"
                                timer.isRunning -> "Pause"
                                timer.hasStarted -> "Resume"
                                else -> "Start Focus"
                            },
                            icon = if (timer.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            testTag = "focus_start_pause_btn",
                            onClick = onToggleRunning
                        )
                    }

                    // Emergency Pause button available anytime a focus session is active
                    if (timer.mode == TimerMode.FOCUS && timer.hasStarted && !timer.isEmergencyPaused) {
                        OutlinedButton(
                            onClick = { showEmergencyDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.warningText),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.warningTint,
                                contentColor = colors.warningText
                            ),
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("emergency_pause_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Emergency,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Emergency Pause", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    StudySyncOutlinedButton(
                        text = "Reset",
                        icon = Icons.Outlined.Refresh,
                        testTag = "focus_reset_btn",
                        onClick = onReset
                    )
                    if (!timer.isHourlyRefreshPeriod) {
                        StudySyncOutlinedButton(
                            text = if (timer.isMandatoryMidSessionBreak) "Resume Focus" else "Skip",
                            icon = Icons.Outlined.SkipNext,
                            testTag = "focus_skip_btn",
                            onClick = onSkip
                        )
                    }
                }
            }
        }
        }

        // Focus Music & Ambient Soundscapes Card (ALWAYS accessible even in distraction-free mode!)
        item(key = "soundscape_card") {
        FocusSoundscapeCard(
            audioState = uiState.audio,
            onSelectTrack = onSelectAudioTrack,
            onTogglePlay = onToggleAudioPlayback,
            onVolumeChange = onSetAudioVolume,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 980.dp)
        )
        }

        // Details Grid (hidden in Distraction-Free mode)
        if (!timer.distractionFree) {
            item(key = "details_grid") {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 980.dp)
            ) {
                val twoCol = maxWidth >= 680.dp
                if (twoCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        BreakAndLevelingCard(
                            uiState = uiState,
                            onUpdateBreakCadence = onUpdateBreakCadence,
                            onUpdateAdaptiveLeveling = onUpdateAdaptiveLeveling,
                            onOpenLevelingSystem = onOpenLevelingSystem,
                            modifier = Modifier.weight(1f)
                        )
                        CurrentFocusTargetCard(
                            selectedSubject = timer.focusSubject,
                            subjectOptions = subjectOptions,
                            subjectMenuOpen = subjectMenuOpen,
                            onSubjectMenuChange = { subjectMenuOpen = it },
                            onSelectSubject = onSelectSubject,
                            taskLabel = timer.focusTaskLabel,
                            onTaskLabelChange = onTaskLabelChange,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        BreakAndLevelingCard(
                            uiState = uiState,
                            onUpdateBreakCadence = onUpdateBreakCadence,
                            onUpdateAdaptiveLeveling = onUpdateAdaptiveLeveling,
                            onOpenLevelingSystem = onOpenLevelingSystem,
                            modifier = Modifier.fillMaxWidth()
                        )
                        CurrentFocusTargetCard(
                            selectedSubject = timer.focusSubject,
                            subjectOptions = subjectOptions,
                            subjectMenuOpen = subjectMenuOpen,
                            onSubjectMenuChange = { subjectMenuOpen = it },
                            onSelectSubject = onSelectSubject,
                            taskLabel = timer.focusTaskLabel,
                            onTaskLabelChange = onTaskLabelChange,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusSoundscapeCard(
    audioState: FocusAudioUiState,
    onSelectTrack: (FocusSoundTrack) -> Unit,
    onTogglePlay: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    StudySyncCard(modifier = modifier, contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Headphones,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column {
                        Text(
                            text = "Focus Music & Ambient Soundscapes",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = if (audioState.isPlaying) {
                                "Playing: ${audioState.selectedTrack.title}"
                            } else {
                                "Choose a soundscape to boost concentration"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (audioState.isPlaying) MaterialTheme.colorScheme.primary else colors.onSurfaceMuted
                        )
                    }
                }

                StudySyncPrimaryButton(
                    text = if (audioState.isPlaying) "Stop" else "Play",
                    icon = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    testTag = "audio_play_toggle_btn",
                    onClick = onTogglePlay
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FocusSoundTrack.entries.forEach { track ->
                    val selected = audioState.selectedTrack == track
                    val trackIcon: ImageVector = when (track) {
                        FocusSoundTrack.WHITE_NOISE -> Icons.Outlined.GraphicEq
                        FocusSoundTrack.BROWN_NOISE -> Icons.Outlined.GraphicEq
                        FocusSoundTrack.WATERFALL -> Icons.Outlined.Waves
                        FocusSoundTrack.RAINFALL -> Icons.Outlined.WaterDrop
                        FocusSoundTrack.MINECRAFT_AMBIENT -> Icons.Outlined.MusicNote
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else colors.surfaceSubtle,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else colors.outline
                        ),
                        modifier = Modifier
                            .testTag("audio_track_${track.id}")
                            .clickable { onSelectTrack(track) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = trackIcon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else colors.onSurfaceMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Volume Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.VolumeUp,
                    contentDescription = "Soundscape volume",
                    tint = colors.onSurfaceMuted,
                    modifier = Modifier.size(20.dp)
                )
                Slider(
                    value = audioState.volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audio_volume_slider")
                )
                Text(
                    text = "${(audioState.volume * 100).roundToInt()}%",
                    style = StudySyncTextTokens.MonoMedium,
                    color = colors.onSurfaceMuted
                )
            }
        }
    }
}

@Composable
private fun BreakAndLevelingCard(
    uiState: StudySyncUiState,
    onUpdateBreakCadence: (intervalMinutes: Int, breakMinutes: Int, enforceAutoBreaks: Boolean) -> Unit,
    onUpdateAdaptiveLeveling: (Boolean) -> Unit,
    onOpenLevelingSystem: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    val prefs = uiState.preferences

    StudySyncCard(modifier = modifier, contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Adaptive Leveling Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoGraph,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Study Level & Break Cadence",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface
                    )
                }
                StudySyncPill(
                    text = "Level ${prefs.level}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            // Level XP Progress
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${prefs.xp} XP total · ${prefs.focusSessionsCompleted} sessions",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Next: ${prefs.nextSessionTargetMinutes}m",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    val progress = (prefs.xpInCurrentLevel.toFloat() / prefs.xpRequiredForNextLevel.coerceAtLeast(1).toFloat())
                        .coerceIn(0.08f, 1f)
                    GradientProgressBar(progress = progress, heightDp = 7)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateAdaptiveLeveling(!prefs.adaptiveLevelingEnabled) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = prefs.adaptiveLevelingEnabled,
                            onCheckedChange = onUpdateAdaptiveLeveling,
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = "Auto-increase session length (+${prefs.levelIncrementMinutes}m) each day/level",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface
                        )
                    }
                    TextButton(
                        onClick = onOpenLevelingSystem,
                        modifier = Modifier.testTag("open_leveling_from_focus_btn")
                    ) {
                        Text("Configure Day 1 Time & Daily Level Ladder →")
                    }
                }
            }

            HorizontalDivider(color = colors.outline)

            // Mandatory Hourly Refresh Rule (> 1 hour)
            val hourlyRefreshActive = prefs.focusMinutes > StudySyncUtils.HOURLY_REFRESH_THRESHOLD_MINUTES
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (hourlyRefreshActive) colors.successTint else colors.surfaceSubtle,
                border = BorderStroke(1.dp, if (hourlyRefreshActive) colors.success else colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hourly_refresh_rule_card")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Coffee,
                        contentDescription = null,
                        tint = if (hourlyRefreshActive) colors.successText else colors.onSurfaceMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Hourly 10m Refresh (> 1 hr)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hourlyRefreshActive) colors.successText else colors.onSurface
                        )
                        Text(
                            text = if (hourlyRefreshActive) {
                                val count = StudySyncUtils.hourlyRefreshCountForMinutes(prefs.focusMinutes)
                                "Active for this ${prefs.focusMinutes}m session: $count × 10-min mandatory refresh after every 60 minutes."
                            } else {
                                "Automatically gives you a mandatory 10-minute refresh every hour whenever study/focus time exceeds 60 minutes."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hourlyRefreshActive) colors.successText else colors.onSurfaceMuted
                        )
                    }
                    StudySyncPill(
                        text = if (hourlyRefreshActive) "ACTIVE" else "AUTO >1h",
                        containerColor = if (hourlyRefreshActive) colors.success else colors.outline,
                        contentColor = if (hourlyRefreshActive) Color.White else colors.onSurface
                    )
                }
            }

            // Mandatory Break Cadence (30m / 60m -> 5m / 10m)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onUpdateBreakCadence(
                            prefs.breakIntervalMinutes,
                            prefs.mandatoryBreakMinutes,
                            !prefs.enforceAutoBreaks
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Scheduled Recharge Breaks",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Automatically pause focus for a short break at your chosen interval",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted
                    )
                }
                Checkbox(
                    checked = prefs.enforceAutoBreaks,
                    onCheckedChange = {
                        onUpdateBreakCadence(prefs.breakIntervalMinutes, prefs.mandatoryBreakMinutes, it)
                    },
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Break Interval", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(30 to "Every 30 min", 60 to "Every 60 min").forEach { (mins, label) ->
                        val active = prefs.breakIntervalMinutes == mins
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else colors.surfaceSubtle,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else colors.outline),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("break_interval_${mins}m")
                                .clickable {
                                    onUpdateBreakCadence(mins, prefs.mandatoryBreakMinutes, prefs.enforceAutoBreaks)
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else colors.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }

                Text("Break Duration", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5 to "5 min break", 10 to "10 min break").forEach { (mins, label) ->
                        val active = prefs.mandatoryBreakMinutes == mins
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else colors.surfaceSubtle,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else colors.outline),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("break_length_${mins}m")
                                .clickable {
                                    onUpdateBreakCadence(prefs.breakIntervalMinutes, mins, prefs.enforceAutoBreaks)
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else colors.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentFocusTargetCard(
    selectedSubject: String,
    subjectOptions: List<String>,
    subjectMenuOpen: Boolean,
    onSubjectMenuChange: (Boolean) -> Unit,
    onSelectSubject: (String) -> Unit,
    taskLabel: String,
    onTaskLabelChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    StudySyncCard(modifier = modifier, contentPadding = PaddingValues(18.dp)) {
        Text(
            text = "Current Focus Target",
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Subject",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable { onSubjectMenuChange(true) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedSubject,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface
                    )
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = "Select focus subject",
                        tint = colors.onSurfaceMuted
                    )
                }
            }
            DropdownMenu(
                expanded = subjectMenuOpen,
                onDismissRequest = { onSubjectMenuChange(false) }
            ) {
                subjectOptions.forEach { subj ->
                    DropdownMenuItem(
                        text = { Text(subj) },
                        onClick = {
                            onSelectSubject(subj)
                            onSubjectMenuChange(false)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = taskLabel,
            onValueChange = onTaskLabelChange,
            label = { Text("Current task") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
