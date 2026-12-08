package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalContext
import com.example.blocker.FocusBlockerPrefs
import com.example.data.local.BlockedAppEntity
import com.example.data.preferences.UserPreferences
import com.example.notifications.StudySyncNotificationHelper
import com.example.ui.StudySyncUiState
import com.example.ui.StudySyncUtils
import com.example.ui.components.StudySyncCard
import com.example.ui.components.StudySyncPill
import com.example.ui.components.StudySyncPrimaryButton
import com.example.ui.theme.StudySyncTheme

@Composable
fun SettingsScreen(
    uiState: StudySyncUiState,
    isSignedIn: Boolean,
    signedInEmail: String?,
    signedInName: String?,
    isAuthLoading: Boolean,
    authError: String?,
    onSavePreferences: (UserPreferences) -> Unit,
    onToggleBlockedApp: (BlockedAppEntity) -> Unit,
    onRemoveBlockedApp: (String) -> Unit,
    onAddBlockedApp: (String, String) -> Unit,
    onResetData: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onScheduleQuickReminder: (delayMinutes: Int) -> Unit
) {
    val context = LocalContext.current
    val colors = StudySyncTheme.colors
    val prefs = uiState.preferences

    var displayName by remember(prefs.displayName) { mutableStateOf(prefs.displayName) }
    var majorAndYear by remember(prefs.majorAndYear) { mutableStateOf(prefs.majorAndYear) }
    var dailyTargetText by remember(prefs.dailyStudyTargetHours) { mutableStateOf(prefs.dailyStudyTargetHours.toString()) }

    var blockerEnabled by remember(prefs.blockerMasterEnabled) { mutableStateOf(prefs.blockerMasterEnabled) }
    var strictness by remember(prefs.blockerStrictness) { mutableStateOf(prefs.blockerStrictness) }
    var strictnessMenuOpen by remember { mutableStateOf(false) }

    var newAppInput by remember { mutableStateOf("") }
    var newAppCategory by remember { mutableStateOf("Social") }
    var newAppCatMenuOpen by remember { mutableStateOf(false) }

    var focusMinText by remember(prefs.focusMinutes) { mutableStateOf(prefs.focusMinutes.toString()) }
    var shortMinText by remember(prefs.shortBreakMinutes) { mutableStateOf(prefs.shortBreakMinutes.toString()) }
    var longMinText by remember(prefs.longBreakMinutes) { mutableStateOf(prefs.longBreakMinutes.toString()) }
    var longBreakAfterText by remember(prefs.longBreakAfter) { mutableStateOf(prefs.longBreakAfter.toString()) }

    var autoStartBreaks by remember(prefs.autoStartBreaks) { mutableStateOf(prefs.autoStartBreaks) }
    var distractionFreeOnStart by remember(prefs.distractionFreeOnStart) { mutableStateOf(prefs.distractionFreeOnStart) }
    var adaptiveLevelingEnabled by remember(prefs.adaptiveLevelingEnabled) { mutableStateOf(prefs.adaptiveLevelingEnabled) }
    var emergencyPauseMinText by remember(prefs.emergencyPauseDurationMinutes) { mutableStateOf(prefs.emergencyPauseDurationMinutes.toString()) }
    var visibleOnLeaderboard by remember(prefs.visibleOnLeaderboard) { mutableStateOf(prefs.visibleOnLeaderboard) }

    var deadlineAlerts by remember(prefs.deadlineAlerts) { mutableStateOf(prefs.deadlineAlerts) }
    var studyBlockReminders by remember(prefs.studyBlockReminders) { mutableStateOf(prefs.studyBlockReminders) }
    var dailyRecap by remember(prefs.dailyRecap) { mutableStateOf(prefs.dailyRecap) }

    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Study Data?") },
            text = { Text("This restores default study blocks, tasks, assignments, SMART goals, blocked apps, and preferences.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetData()
                }) {
                    Text("Reset", color = colors.dangerText)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val initials = remember(displayName) { StudySyncUtils.initialsFor(displayName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item(key = "settings_header") {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 600.dp
            val doSave = {
                onSavePreferences(
                    prefs.copy(
                        displayName = displayName.trim().ifEmpty { "Student" },
                        majorAndYear = majorAndYear.trim().ifEmpty { "General Studies" },
                        dailyStudyTargetHours = (dailyTargetText.toFloatOrNull() ?: 4.0f).coerceIn(1f, 12f),
                        blockerMasterEnabled = blockerEnabled,
                        blockerStrictness = strictness,
                        focusMinutes = (focusMinText.toIntOrNull() ?: 25).coerceIn(5, 120),
                        shortBreakMinutes = (shortMinText.toIntOrNull() ?: 5).coerceIn(1, 30),
                        longBreakMinutes = (longMinText.toIntOrNull() ?: 15).coerceIn(5, 60),
                        longBreakAfter = (longBreakAfterText.toIntOrNull() ?: 4).coerceIn(2, 8),
                        autoStartBreaks = autoStartBreaks,
                        distractionFreeOnStart = distractionFreeOnStart,
                        adaptiveLevelingEnabled = adaptiveLevelingEnabled,
                        emergencyPauseDurationMinutes = (emergencyPauseMinText.toIntOrNull() ?: 5).coerceIn(1, 15),
                        visibleOnLeaderboard = visibleOnLeaderboard,
                        deadlineAlerts = deadlineAlerts,
                        studyBlockReminders = studyBlockReminders,
                        dailyRecap = dailyRecap
                    )
                )
            }
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Settings", style = MaterialTheme.typography.headlineLarge, color = colors.onSurface)
                        Text(
                            "Manage Focus Mode app blocking, Pomodoro defaults, and study reminders.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceMuted
                        )
                    }
                    StudySyncPrimaryButton(
                        text = "Save Preferences",
                        icon = Icons.Outlined.Check,
                        testTag = "save_settings_btn",
                        onClick = doSave
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Settings", style = MaterialTheme.typography.headlineLarge, color = colors.onSurface)
                        Text(
                            "Manage Focus Mode app blocking, Pomodoro defaults, and study reminders.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted
                        )
                    }
                    StudySyncPrimaryButton(
                        text = "Save Preferences",
                        icon = Icons.Outlined.Check,
                        testTag = "save_settings_btn",
                        onClick = doSave
                    )
                }
            }
        }
        }

        // Confirmation Banner
        if (uiState.settingsBannerMessage != null) {
        item(key = "settings_banner") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.successTint,
                border = BorderStroke(1.dp, colors.success),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.successText)
                    Text(
                        text = uiState.settingsBannerMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.successText
                    )
                }
            }
        }
        }

        // 1. Student Profile
        item(key = "profile_card") {
        StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Column {
                    Text("Student Profile", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                    Text(
                        "Personalizes your dashboard greeting and daily study target",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 640.dp
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = majorAndYear,
                            onValueChange = { majorAndYear = it },
                            label = { Text("Major & Year") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dailyTargetText,
                            onValueChange = { dailyTargetText = it },
                            label = { Text("Daily Target (hrs)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = majorAndYear,
                            onValueChange = { majorAndYear = it },
                            label = { Text("Major & Year") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = dailyTargetText,
                            onValueChange = { dailyTargetText = it },
                            label = { Text("Daily Study Target (hrs)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = colors.outline)
            Spacer(modifier = Modifier.height(14.dp))

            // Optional Google Account Sign-In / Sign-Out inside Profile Settings
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Google Account",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface
                                )
                                StudySyncPill(
                                    text = if (isSignedIn) "Signed In" else "Optional",
                                    containerColor = if (isSignedIn) colors.successTint else MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = if (isSignedIn) colors.successText else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = if (isSignedIn) {
                                    signedInEmail?.takeIf { it.isNotBlank() }
                                        ?: signedInName?.takeIf { it.isNotBlank() }
                                        ?: "Connected to Google"
                                } else {
                                    "Sign in to sync your study level and unlock Friends & Leaderboard. All other study tools work without an account."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceMuted
                            )
                        }
                    }

                    if (!authError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.dangerTint,
                            border = BorderStroke(1.dp, colors.danger),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authError,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.dangerText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (isSignedIn) {
                        OutlinedButton(
                            onClick = onSignOut,
                            enabled = !isAuthLoading,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_btn")
                        ) {
                            Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Button(
                            onClick = onSignInWithGoogle,
                            enabled = !isAuthLoading,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("settings_google_sign_in_btn")
                        ) {
                            if (isAuthLoading) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Signing in...", style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(Icons.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
        }

        // 2. Procrastination Prevention: App & Website Blocker
        item(key = "blocker_card") {
        StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Study Mode App & Site Blocker",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            StudySyncPill(
                                text = "${uiState.activeBlockedAppsCount} blocked",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "Automatically restrict distracting apps and websites whenever a Focus Mode session is active.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceMuted
                        )
                    }
                }

                // System App Blocker Service Status
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (uiState.isAccessibilityBlockerEnabled) colors.successTint else colors.warningTint,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isAccessibilityBlockerEnabled) colors.success else colors.warningText
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = if (uiState.isAccessibilityBlockerEnabled) colors.successText else colors.warningText
                            )
                            Column {
                                Text(
                                    text = if (uiState.isAccessibilityBlockerEnabled) {
                                        "System App Blocker Enabled"
                                    } else {
                                        "Enable Android App Blocker Service"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (uiState.isAccessibilityBlockerEnabled) colors.successText else colors.warningText
                                )
                                Text(
                                    text = if (uiState.isAccessibilityBlockerEnabled) {
                                        "Selected apps are actively intercepted and blocked during focus sessions."
                                    } else {
                                        "Turn on StudySync Focus App Blocker in Accessibility Settings to block apps system-wide."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (uiState.isAccessibilityBlockerEnabled) colors.successText else colors.warningText
                                )
                            }
                        }
                        if (!uiState.isAccessibilityBlockerEnabled) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { FocusBlockerPrefs.openAccessibilitySettings(context) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.warningText),
                                modifier = Modifier.testTag("open_accessibility_settings_btn")
                            ) {
                                Text("Enable")
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { blockerEnabled = !blockerEnabled }
                ) {
                    Checkbox(
                        checked = blockerEnabled,
                        onCheckedChange = { blockerEnabled = it },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = "Active in Focus Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface
                    )
                }

                // Strictness Selector
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Blocking Strictness", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                        Text(
                            "Choose whether blocked apps can be temporarily unblocked mid-session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceMuted
                        )
                        Box {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.outlineStrong),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clickable { strictnessMenuOpen = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (strictness == "strict") {
                                            "Strict (Locked until timer ends)"
                                        } else {
                                            "Standard (Allow 5m emergency pause)"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurface
                                    )
                                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = colors.onSurfaceMuted)
                                }
                            }
                            DropdownMenu(
                                expanded = strictnessMenuOpen,
                                onDismissRequest = { strictnessMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Standard (Allow 5m emergency pause)") },
                                    onClick = { strictness = "standard"; strictnessMenuOpen = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Strict (Locked until timer ends)") },
                                    onClick = { strictness = "strict"; strictnessMenuOpen = false }
                                )
                            }
                        }
                    }
                }

                // Add Custom App / Domain
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newAppInput,
                        onValueChange = { newAppInput = it },
                        placeholder = { Text("Add app or domain to block (e.g., twitch.tv, Steam)...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_blocked_app_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.outlineStrong),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clickable { newAppCatMenuOpen = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(newAppCategory, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = colors.onSurfaceMuted)
                                }
                            }
                            DropdownMenu(
                                expanded = newAppCatMenuOpen,
                                onDismissRequest = { newAppCatMenuOpen = false }
                            ) {
                                listOf("Social", "Video", "Gaming", "Messaging").forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat) },
                                        onClick = { newAppCategory = cat; newAppCatMenuOpen = false }
                                    )
                                }
                            }
                        }
                        StudySyncPrimaryButton(
                            text = "Add to Blocklist",
                            icon = Icons.Outlined.Block,
                            testTag = "add_to_blocklist_btn",
                            onClick = {
                                if (newAppInput.trim().isNotEmpty()) {
                                    onAddBlockedApp(newAppInput, newAppCategory)
                                    newAppInput = ""
                                }
                            }
                        )
                    }
                }

                // Blocked Apps Grid
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val twoCol = maxWidth >= 640.dp
                    val cols = if (twoCol) 2 else 1
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.blockedApps.chunked(cols).forEach { rowApps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowApps.forEach { app ->
                                    BlockedAppRow(
                                        app = app,
                                        onToggle = { onToggleBlockedApp(app) },
                                        onRemove = { onRemoveBlockedApp(app.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (cols == 2 && rowApps.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // 3. Pomodoro & Focus Defaults
        item(key = "pomodoro_card") {
        StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column {
                    Text("Pomodoro & Focus Defaults", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                    Text(
                        "Default session intervals used across Dashboard and Focus Mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = focusMinText,
                        onValueChange = { focusMinText = it.filter(Char::isDigit) },
                        label = { Text("Focus (m)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = shortMinText,
                        onValueChange = { shortMinText = it.filter(Char::isDigit) },
                        label = { Text("Short (m)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = longMinText,
                        onValueChange = { longMinText = it.filter(Char::isDigit) },
                        label = { Text("Long (m)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = longBreakAfterText,
                        onValueChange = { longBreakAfterText = it.filter(Char::isDigit) },
                        label = { Text("Break After") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = colors.outline)

                SettingsToggleRow(
                    title = "Auto-start breaks",
                    subtitle = "Transition into short or long breaks automatically when focus ends",
                    checked = autoStartBreaks,
                    onCheckedChange = { autoStartBreaks = it }
                )
                SettingsToggleRow(
                    title = "Distraction-free layout on start",
                    subtitle = "Hide sidebar navigation automatically when starting a Pomodoro timer",
                    checked = distractionFreeOnStart,
                    onCheckedChange = { distractionFreeOnStart = it }
                )
                SettingsToggleRow(
                    title = "Adaptive study leveling (+${prefs.levelIncrementMinutes}m per session)",
                    subtitle = "Automatically lengthen your next study session after every completed session",
                    checked = adaptiveLevelingEnabled,
                    onCheckedChange = { adaptiveLevelingEnabled = it }
                )
                SettingsToggleRow(
                    title = "Appear on Friends & Global Leaderboard",
                    subtitle = "Share your non-private study level, XP, and focus minutes on the leaderboard",
                    checked = visibleOnLeaderboard,
                    onCheckedChange = { visibleOnLeaderboard = it }
                )
                OutlinedTextField(
                    value = emergencyPauseMinText,
                    onValueChange = { emergencyPauseMinText = it.filter(Char::isDigit) },
                    label = { Text("Emergency Pause Window (minutes)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        }

        // 4. Notifications & Reminders (Main-Screen Heads-Up Pop-Ups)
        item(key = "notifications_card") {
        StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notifications & Pop-Up Alerts", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                        Text(
                            "Heads-up notifications pop up on your phone's main screen for focus timers, 10m hourly refreshes, and deadlines.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceMuted
                        )
                    }
                    StudySyncPill(
                        text = if (uiState.isNotificationsEnabled) "ON" else "OFF",
                        containerColor = if (uiState.isNotificationsEnabled) colors.successTint else colors.warningTint,
                        contentColor = if (uiState.isNotificationsEnabled) colors.successText else colors.warningText
                    )
                }

                // Live System Pop-Up Notification Permission Status Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (uiState.isNotificationsEnabled) colors.successTint else colors.warningTint,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isNotificationsEnabled) colors.success else colors.warningText
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.isNotificationsEnabled) {
                                    Icons.Outlined.NotificationsActive
                                } else {
                                    Icons.Outlined.NotificationsOff
                                },
                                contentDescription = null,
                                tint = if (uiState.isNotificationsEnabled) colors.successText else colors.warningText
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.isNotificationsEnabled) {
                                        "Main-Screen Pop-Up Alerts Ready"
                                    } else {
                                        "Allow Phone Pop-Up Notifications"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (uiState.isNotificationsEnabled) colors.successText else colors.warningText
                                )
                                Text(
                                    text = if (uiState.isNotificationsEnabled) {
                                        "High-priority banners will pop up on your phone screen and lock screen."
                                    } else {
                                        "Grant notification permission so StudySync alerts pop up on your main screen."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (uiState.isNotificationsEnabled) colors.successText else colors.warningText
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.isNotificationsEnabled) {
                                Button(
                                    onClick = onSendTestNotification,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.success),
                                    modifier = Modifier.testTag("send_test_popup_notification_btn")
                                ) {
                                    Text("Send Test Pop-Up")
                                }
                                OutlinedButton(
                                    onClick = { StudySyncNotificationHelper.openNotificationSettings(context) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, colors.success),
                                    modifier = Modifier.testTag("open_notification_settings_btn")
                                ) {
                                    Text("System Settings", color = colors.successText)
                                }
                            } else {
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.warningText),
                                    modifier = Modifier.testTag("enable_popup_notifications_btn")
                                ) {
                                    Text("Enable Pop-Ups")
                                }
                                OutlinedButton(
                                    onClick = { StudySyncNotificationHelper.openNotificationSettings(context) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, colors.warningText),
                                    modifier = Modifier.testTag("open_notification_settings_btn")
                                ) {
                                    Text("Settings", color = colors.warningText)
                                }
                            }
                        }
                    }
                }

                // Quick Main-Screen Study Reminder Scheduler
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Quick Main-Screen Study Reminder",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Schedule a pop-up alert on your phone screen to remind you when it's time to study:",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1 to "1 min", 5 to "5 min", 15 to "15 min", 30 to "30 min").forEach { (mins, label) ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_reminder_${mins}m_btn")
                                        .clickable { onScheduleQuickReminder(mins) }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                SettingsToggleRow(
                    title = "Assignment deadline alerts",
                    subtitle = "Pop up alerts on your phone screen when adding and approaching due dates",
                    checked = deadlineAlerts,
                    onCheckedChange = { deadlineAlerts = it }
                )
                SettingsToggleRow(
                    title = "Study block start reminders",
                    subtitle = "Pop up a heads-up reminder 10 minutes before scheduled study sessions",
                    checked = studyBlockReminders,
                    onCheckedChange = { studyBlockReminders = it }
                )
                SettingsToggleRow(
                    title = "Daily productivity recap",
                    subtitle = "Summarize completed tasks and focus hours at 8:00 PM",
                    checked = dailyRecap,
                    onCheckedChange = { dailyRecap = it }
                )
            }
        }
        }

        // 5. Local Data Reset
        item(key = "local_data_card") {
        StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Local Study Data", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                    Text(
                        "Clear locally saved study blocks and reset preferences to defaults.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.danger),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.dangerTint,
                        contentColor = colors.dangerText
                    ),
                    modifier = Modifier.testTag("reset_study_data_btn")
                ) {
                    Text("Reset Study Data", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        }
    }
}

@Composable
private fun BlockedAppRow(
    app: BlockedAppEntity,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (app.blocked) colors.dangerTint else colors.surfaceSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (app.blocked) Icons.Outlined.Block else Icons.Outlined.Apps,
                        contentDescription = null,
                        tint = if (app.blocked) colors.dangerText else colors.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (app.packageName.isNotBlank()) {
                            "${app.packageName} · ${app.category}"
                        } else {
                            "${app.domain} · ${app.category}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = app.blocked,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                )
                IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Remove ${app.name}",
                        tint = colors.onSurfaceMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = StudySyncTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceMuted)
        }
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
        )
    }
}
