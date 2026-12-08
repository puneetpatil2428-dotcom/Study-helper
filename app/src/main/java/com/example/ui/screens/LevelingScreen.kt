package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.StudySyncUiState
import com.example.ui.StudySyncUtils
import com.example.ui.components.StudySyncCard
import com.example.ui.components.StudySyncPill
import com.example.ui.components.StudySyncPrimaryButton
import com.example.ui.theme.StudySyncTextTokens
import com.example.ui.theme.StudySyncTheme

private data class DailyLevelStep(
    val levelNumber: Int,
    val targetMinutes: Int,
    val deltaFromPrev: Int,
    val hourlyRefreshCount: Int,
    val dateLabel: String,
    val isCompleted: Boolean,
    val isCurrent: Boolean,
    val atCap: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LevelingScreen(
    uiState: StudySyncUiState,
    onSyncPlanLive: (day1Minutes: Int, dailyIncrementMinutes: Int, maxCapMinutes: Int) -> Unit,
    onSavePlan: (day1Minutes: Int, dailyIncrementMinutes: Int, maxCapMinutes: Int, resetToDayOne: Boolean) -> Unit,
    onStartLevelFocus: (targetMinutes: Int) -> Unit,
    onCompleteTodayLevel: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val colors = StudySyncTheme.colors
    val prefs = uiState.preferences

    var day1InputText by remember { mutableStateOf(prefs.levelingDay1Minutes.toString()) }
    var incrementInputText by remember { mutableStateOf(prefs.levelIncrementMinutes.toString()) }
    var capMinutes by remember { mutableIntStateOf(prefs.levelingCapMinutes) }
    var lastSyncedDay1 by remember { mutableIntStateOf(prefs.levelingDay1Minutes) }
    var lastSyncedInc by remember { mutableIntStateOf(prefs.levelIncrementMinutes) }
    var lastSyncedCap by remember { mutableIntStateOf(prefs.levelingCapMinutes) }
    var previewHorizonDays by remember { mutableIntStateOf(14) }

    // Sync inputs if preferences are updated externally (e.g., DataStore initial load or reset)
    LaunchedEffect(prefs.levelingDay1Minutes, prefs.levelIncrementMinutes, prefs.levelingCapMinutes) {
        if (prefs.levelingDay1Minutes != lastSyncedDay1) {
            day1InputText = prefs.levelingDay1Minutes.toString()
            lastSyncedDay1 = prefs.levelingDay1Minutes
        }
        if (prefs.levelIncrementMinutes != lastSyncedInc) {
            incrementInputText = prefs.levelIncrementMinutes.toString()
            lastSyncedInc = prefs.levelIncrementMinutes
        }
        if (prefs.levelingCapMinutes != lastSyncedCap) {
            capMinutes = prefs.levelingCapMinutes
            lastSyncedCap = prefs.levelingCapMinutes
        }
    }

    val typedDay1 = day1InputText.toIntOrNull()
    val typedIncrement = incrementInputText.toIntOrNull()
    val day1InputInvalid = day1InputText.isNotEmpty() && (typedDay1 == null || typedDay1 !in 5..180)
    val incrementInputInvalid = incrementInputText.isNotEmpty() && (typedIncrement == null || typedIncrement !in 1..30)

    val draftDay1 = (typedDay1 ?: prefs.levelingDay1Minutes).coerceIn(5, 180)
    val draftIncrement = (typedIncrement ?: prefs.levelIncrementMinutes).coerceIn(1, 30)
    val draftCap = capMinutes.coerceIn(draftDay1, 360)

    // Auto-sync valid typed changes to DataStore & Focus Mode timer without clobbering active typing
    LaunchedEffect(day1InputText, incrementInputText, capMinutes) {
        val validDay1 = day1InputText.toIntOrNull()?.takeIf { it in 5..180 } ?: return@LaunchedEffect
        val validInc = incrementInputText.toIntOrNull()?.takeIf { it in 1..30 } ?: return@LaunchedEffect
        val validCap = capMinutes.coerceIn(validDay1, 360)
        if (validDay1 == lastSyncedDay1 && validInc == lastSyncedInc && validCap == lastSyncedCap) {
            return@LaunchedEffect
        }
        delay(200L)
        lastSyncedDay1 = validDay1
        lastSyncedInc = validInc
        lastSyncedCap = validCap
        onSyncPlanLive(validDay1, validInc, validCap)
    }

    val currentLevel = prefs.level.coerceAtLeast(1)
    val todayTargetMinutes = (draftDay1 + (currentLevel - 1) * draftIncrement).coerceIn(5, draftCap)
    val tomorrowTargetMinutes = (draftDay1 + currentLevel * draftIncrement).coerceIn(5, draftCap)

    val todayEpoch = remember { StudySyncUtils.currentLocalEpochDay() }
    val loggedTodayMinutes = if (prefs.todayLoggedEpochDay == todayEpoch) {
        prefs.todayLoggedLevelMinutes
    } else {
        0
    }
    val todayProgress = (loggedTodayMinutes.toFloat() / todayTargetMinutes.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    // Compute daily level ladder live from draft settings so changes preview immediately
    val levelLadder = remember(draftDay1, draftIncrement, draftCap, currentLevel, previewHorizonDays) {
        val startLevel = (currentLevel - 2).coerceAtLeast(1)
        val endLevel = currentLevel + previewHorizonDays - 1
        (startLevel..endLevel).map { lvl ->
            val target = (draftDay1 + (lvl - 1) * draftIncrement).coerceIn(5, draftCap)
            val prevTarget = if (lvl == 1) target else (draftDay1 + (lvl - 2) * draftIncrement).coerceIn(5, draftCap)
            val delta = if (lvl == 1) 0 else (target - prevTarget).coerceAtLeast(0)
            val offsetFromToday = lvl - currentLevel
            DailyLevelStep(
                levelNumber = lvl,
                targetMinutes = target,
                deltaFromPrev = delta,
                hourlyRefreshCount = StudySyncUtils.hourlyRefreshCountForMinutes(target),
                dateLabel = StudySyncUtils.formatOffsetDate(offsetFromToday),
                isCompleted = lvl < currentLevel,
                isCurrent = lvl == currentLevel,
                atCap = target >= draftCap && lvl > 1
            )
        }
    }

    val day7Preview = (draftDay1 + 6 * draftIncrement).coerceIn(5, draftCap)
    val day14Preview = (draftDay1 + 13 * draftIncrement).coerceIn(5, draftCap)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item(key = "leveling_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Study Leveling System",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onSurface
                )
                Text(
                    text = "Enter your Day 1 study time and level up automatically every day with steady, sustainable increments.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceMuted
                )
            }
        }

        // Confirmation / Level-up Banner
        if (uiState.levelingBannerMessage != null) {
            item(key = "leveling_banner") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.successTint,
                    border = BorderStroke(1.dp, colors.success),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDismissBanner)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colors.successText
                        )
                        Text(
                            text = uiState.levelingBannerMessage,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.successText
                        )
                    }
                }
            }
        }

        // Today's Active Level Hero Card
        item(key = "level_hero_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoGraph,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "LEVEL $currentLevel · DAY $currentLevel",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${prefs.xp} XP · ${prefs.currentStreak} streak",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "TODAY'S LEVEL TARGET",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "${todayTargetMinutes} min",
                                style = StudySyncTextTokens.MonoLarge,
                                color = Color.White,
                                modifier = Modifier.testTag("today_level_target_text")
                            )
                            Text(
                                text = "Day 1 started at ${draftDay1}m · +${draftIncrement}m/day",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            val todayRefreshCount = StudySyncUtils.hourlyRefreshCountForMinutes(todayTargetMinutes)
                            if (todayRefreshCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = "Includes $todayRefreshCount × 10m hourly refresh",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.22f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "NEXT LEVEL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = "Lv ${currentLevel + 1} · ${tomorrowTargetMinutes}m",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Today's level progress bar
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Logged today: ${loggedTodayMinutes}m / ${todayTargetMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                text = "${(todayProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(todayProgress.coerceAtLeast(0.04f))
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                lastSyncedDay1 = draftDay1
                                lastSyncedInc = draftIncrement
                                lastSyncedCap = draftCap
                                onSyncPlanLive(draftDay1, draftIncrement, draftCap)
                                onStartLevelFocus(todayTargetMinutes)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.surface,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("start_level_focus_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Focus (${todayTargetMinutes}m)",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.26f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("complete_today_level_btn")
                                .clickable(onClick = onCompleteTodayLevel)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Complete Lv $currentLevel",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Day 1 Starting Time & Daily Increment Setup Card
        item(key = "day1_setup_card") {
            StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Configure Your Level Plan",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = "Pick your Day 1 time — every new day adds your increment automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceMuted
                            )
                        }
                    }

                    // Day 1 Starting Time input + quick presets
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = day1InputText,
                            onValueChange = { input ->
                                day1InputText = input.filter(Char::isDigit).take(3)
                            },
                            label = { Text("Day 1 Starting Study Time (minutes)") },
                            supportingText = {
                                Text(
                                    if (day1InputInvalid) {
                                        "Enter a number between 5 and 180 minutes"
                                    } else {
                                        "Choose between 5 and 180 minutes for Day 1 (Level 1)"
                                    }
                                )
                            },
                            isError = day1InputInvalid,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("level_day1_input")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(15, 20, 25, 30, 45, 60).forEach { preset ->
                                val selected = draftDay1 == preset
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else colors.surfaceSubtle,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else colors.outline
                                    ),
                                    modifier = Modifier
                                        .testTag("day1_preset_${preset}m")
                                        .clickable {
                                            day1InputText = preset.toString()
                                            val nextCap = capMinutes.coerceIn(preset, 360)
                                            capMinutes = nextCap
                                            lastSyncedDay1 = preset
                                            lastSyncedInc = draftIncrement
                                            lastSyncedCap = nextCap
                                            onSyncPlanLive(preset, draftIncrement, nextCap)
                                        }
                                ) {
                                    Text(
                                        text = "${preset}m",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.outline)

                    // Daily Increment selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Daily Level Increment (+minutes every day)",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = incrementInputText,
                                onValueChange = { input ->
                                    incrementInputText = input.filter(Char::isDigit).take(2)
                                },
                                label = { Text("+min/day") },
                                isError = incrementInputInvalid,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .width(106.dp)
                                    .testTag("level_increment_input")
                            )
                            FlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(2, 5, 10, 15).forEach { inc ->
                                    val selected = draftIncrement == inc
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else colors.surfaceSubtle,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else colors.outline
                                        ),
                                        modifier = Modifier
                                            .testTag("increment_preset_${inc}m")
                                            .clickable {
                                                incrementInputText = inc.toString()
                                                lastSyncedDay1 = draftDay1
                                                lastSyncedInc = inc
                                                lastSyncedCap = draftCap
                                                onSyncPlanLive(draftDay1, inc, draftCap)
                                            }
                                    ) {
                                        Text(
                                            text = "+${inc}m",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Max Daily Cap selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Max Daily Target Cap",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(60, 90, 120, 180, 240).forEach { cap ->
                                val selected = draftCap == cap
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else colors.surfaceSubtle,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.secondary else colors.outline
                                    ),
                                    modifier = Modifier
                                        .testTag("cap_preset_${cap}m")
                                        .clickable {
                                            val safeCap = cap.coerceIn(draftDay1, 360)
                                            capMinutes = safeCap
                                            lastSyncedDay1 = draftDay1
                                            lastSyncedInc = draftIncrement
                                            lastSyncedCap = safeCap
                                            onSyncPlanLive(draftDay1, draftIncrement, safeCap)
                                        }
                                ) {
                                    Text(
                                        text = StudySyncUtils.formatDurationMinutes(cap),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Live progression summary pill bar
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "PROGRESSION PREVIEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceMuted
                            )
                            Text(
                                text = "Day 1: ${StudySyncUtils.formatDurationMinutes(draftDay1)}  →  Day 7: ${StudySyncUtils.formatDurationMinutes(day7Preview)}  →  Day 14: ${StudySyncUtils.formatDurationMinutes(day14Preview)}",
                                style = StudySyncTextTokens.MonoMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Action Buttons
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudySyncPrimaryButton(
                            text = "Start Plan from Day 1",
                            icon = Icons.Outlined.RestartAlt,
                            testTag = "start_day1_plan_btn",
                            onClick = {
                                lastSyncedDay1 = draftDay1
                                lastSyncedInc = draftIncrement
                                lastSyncedCap = draftCap
                                onSavePlan(draftDay1, draftIncrement, draftCap, true)
                            }
                        )
                        OutlinedButton(
                            onClick = {
                                lastSyncedDay1 = draftDay1
                                lastSyncedInc = draftIncrement
                                lastSyncedCap = draftCap
                                onSavePlan(draftDay1, draftIncrement, draftCap, false)
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.outlineStrong),
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("update_level_plan_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Update (Keep Lv $currentLevel)",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Daily Level Ladder Header + 14 / 30 Day Horizon Toggle
        item(key = "ladder_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Daily Level Ladder",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Every day increments your focus duration like a new level.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.outline)
                ) {
                    Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf(14 to "14d", 30 to "30d").forEach { (days, label) ->
                            val active = previewHorizonDays == days
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (active) colors.surface else colors.surfaceSubtle,
                                shadowElevation = if (active) 1.dp else 0.dp,
                                modifier = Modifier
                                    .testTag("horizon_${days}d")
                                    .clickable { previewHorizonDays = days }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.onSurface else colors.onSurfaceMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Level Ladder Items (lazily composed for minimal RAM)
        items(items = levelLadder, key = { "level_row_${it.levelNumber}" }) { step ->
            LevelLadderRow(
                step = step,
                onStartFocus = { onStartLevelFocus(step.targetMinutes) }
            )
        }
    }
}

@Composable
private fun LevelLadderRow(
    step: DailyLevelStep,
    onStartFocus: () -> Unit
) {
    val colors = StudySyncTheme.colors
    val containerColor = when {
        step.isCurrent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        step.isCompleted -> colors.successTint.copy(alpha = 0.45f)
        else -> colors.surface
    }
    val borderColor = when {
        step.isCurrent -> MaterialTheme.colorScheme.primary
        step.isCompleted -> colors.success
        else -> colors.outline
    }
    val badgeBg = when {
        step.isCurrent -> MaterialTheme.colorScheme.primary
        step.isCompleted -> colors.success
        else -> colors.surfaceSubtle
    }
    val badgeFg = when {
        step.isCurrent -> MaterialTheme.colorScheme.onPrimary
        step.isCompleted -> Color.White
        else -> colors.onSurfaceMuted
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (step.isCurrent) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("level_ladder_item_${step.levelNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                if (step.isCompleted) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Level ${step.levelNumber} completed",
                        tint = badgeFg,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = "L${step.levelNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = badgeFg
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Day ${step.levelNumber} · Level ${step.levelNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    if (step.isCurrent) {
                        StudySyncPill(
                            text = "TODAY",
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else if (step.isCompleted) {
                        StudySyncPill(
                            text = "CLEARED",
                            containerColor = colors.successTint,
                            contentColor = colors.successText
                        )
                    }
                }
                Text(
                    text = if (step.hourlyRefreshCount > 0) {
                        "${step.dateLabel} · Includes ${step.hourlyRefreshCount}× 10m hourly refresh"
                    } else {
                        step.dateLabel
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = StudySyncUtils.formatDurationMinutes(step.targetMinutes),
                    style = StudySyncTextTokens.MonoMedium,
                    color = if (step.isCurrent) MaterialTheme.colorScheme.primary else colors.onSurface
                )
                when {
                    step.levelNumber == 1 -> {
                        StudySyncPill(
                            text = "Day 1 Base",
                            containerColor = colors.surfaceSubtle,
                            contentColor = colors.onSurfaceMuted
                        )
                    }
                    step.atCap && step.deltaFromPrev == 0 -> {
                        StudySyncPill(
                            text = "Max Cap",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    else -> {
                        StudySyncPill(
                            text = "+${step.deltaFromPrev}m",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (step.isCurrent) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(38.dp)
                        .clickable(onClick = onStartFocus)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Start Level ${step.levelNumber} focus session",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
