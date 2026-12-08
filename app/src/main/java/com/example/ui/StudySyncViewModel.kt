package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.FocusAudioEngine
import com.example.audio.FocusSoundTrack
import com.example.blocker.FocusBlockerPrefs
import com.example.data.local.AssignmentEntity
import com.example.data.local.BlockedAppEntity
import com.example.data.local.SmartGoalEntity
import com.example.data.local.StudyBlockEntity
import com.example.data.local.StudySyncDatabase
import com.example.data.local.TaskEntity
import com.example.data.preferences.SessionCompletionResult
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.StudySyncRepository
import com.example.notifications.StudySyncNotificationHelper
import java.util.Calendar
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

enum class TimerMode(val label: String, val shortLabel: String) {
    FOCUS("Focus Session", "Focus"),
    SHORT_BREAK("Short Break", "Short Break"),
    LONG_BREAK("Long Break", "Long Break")
}

data class FocusAudioUiState(
    val selectedTrack: FocusSoundTrack = FocusSoundTrack.MINECRAFT_AMBIENT,
    val isPlaying: Boolean = false,
    val volume: Float = 0.65f
)

data class TimerUiState(
    val mode: TimerMode = TimerMode.FOCUS,
    val remainingSeconds: Int = 25 * 60,
    val totalSecondsForMode: Int = 25 * 60,
    val isRunning: Boolean = false,
    val hasStarted: Boolean = false,
    val showCompletionBanner: Boolean = false,
    val lastCompletionResult: SessionCompletionResult? = null,
    val distractionFree: Boolean = false,
    val focusSubject: String = "General Study",
    val focusTaskLabel: String = "",
    // Mandatory interval break tracking (5 or 10 min break every 30 or 60 min)
    val focusSecondsSinceLastBreak: Int = 0,
    val focusSecondsSinceHourlyRefresh: Int = 0,
    val isMandatoryMidSessionBreak: Boolean = false,
    val isHourlyRefreshPeriod: Boolean = false,
    val hourlyRefreshCountCompleted: Int = 0,
    val activeBreakDurationMinutes: Int = 5,
    val pausedFocusRemainingSeconds: Int = 0,
    val pausedFocusTotalSeconds: Int = 0,
    // Emergency pause state
    val isEmergencyPaused: Boolean = false,
    val emergencyPauseRemainingSeconds: Int = 0,
    val emergencyPauseReason: String? = null,
    val emergencyPausesUsedInSession: Int = 0
)

data class StudySyncUiState(
    val isLoading: Boolean = true,
    val studyBlocks: List<StudyBlockEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val assignments: List<AssignmentEntity> = emptyList(),
    val smartGoals: List<SmartGoalEntity> = emptyList(),
    val blockedApps: List<BlockedAppEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val timer: TimerUiState = TimerUiState(),
    val audio: FocusAudioUiState = FocusAudioUiState(),
    val isAccessibilityBlockerEnabled: Boolean = false,
    val isNotificationsEnabled: Boolean = false,
    val blockedAttemptAppName: String? = null,
    val searchQuery: String = "",
    val selectedPlannerDay: String = StudySyncUtils.todayShortDayName(),
    val isWeeklyPlannerView: Boolean = false,
    val selectedTaskCategory: String = "All",
    val selectedTaskStatus: String = "All Status",
    val analyticsTimeframe: String = "This Week",
    val settingsBannerMessage: String? = null,
    val levelingBannerMessage: String? = null,
    // Precomputed derived fields to prevent list allocations on every 1-second timer recomposition
    val todayBlocks: List<StudyBlockEntity> = emptyList(),
    val dashboardTasks: List<TaskEntity> = emptyList(),
    val pendingTasksCount: Int = 0,
    val dashboardCompletedTasks: Int = 0,
    val dashboardTotalTasks: Int = 0,
    val todayStudyHours: Float = 0f,
    val weeklyHoursByDay: List<Float> = List(7) { 0f },
    val productivityScorePercent: Int = 0,
    val activeBlockedAppsCount: Int = 0
) {
    val isBlockingAppsRightNow: Boolean
        get() = preferences.blockerMasterEnabled &&
            timer.mode == TimerMode.FOCUS &&
            timer.isRunning &&
            !timer.isEmergencyPaused &&
            !timer.isMandatoryMidSessionBreak
}

private fun Float.round1(): Float = ((this * 10f).roundToInt() / 10f)

private data class LocalScreenState(
    val timer: TimerUiState = TimerUiState(),
    val audio: FocusAudioUiState = FocusAudioUiState(),
    val isAccessibilityBlockerEnabled: Boolean = false,
    val isNotificationsEnabled: Boolean = false,
    val blockedAttemptAppName: String? = null,
    val searchQuery: String = "",
    val selectedPlannerDay: String = StudySyncUtils.todayShortDayName(),
    val isWeeklyPlannerView: Boolean = false,
    val selectedTaskCategory: String = "All",
    val selectedTaskStatus: String = "All Status",
    val analyticsTimeframe: String = "This Week",
    val settingsBannerMessage: String? = null,
    val levelingBannerMessage: String? = null,
    val seeded: Boolean = false
)

class StudySyncViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = StudySyncRepository(
        database = StudySyncDatabase.getInstance(application),
        preferencesRepository = UserPreferencesRepository(application)
    )
    private val audioEngine = FocusAudioEngine()

    private val localState = MutableStateFlow(
        LocalScreenState(
            isAccessibilityBlockerEnabled = FocusBlockerPrefs.isAccessibilityServiceEnabled(appContext)
        )
    )
    private var timerJob: Job? = null
    private var emergencyPauseJob: Job? = null

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                repository.ensureSeeded()
                repository.syncDailyLevelRollover(StudySyncUtils.currentLocalEpochDay())
            } catch (e: Exception) {
                android.util.Log.w("StudySyncViewModel", "Initial seed check warning: ${e.message}")
            } finally {
                localState.update { it.copy(seeded = true) }
            }
        }
        // Sync AccessibilityService blocking state ONLY on actual state transitions (zero per-second GC/IO)
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            combine(
                repository.blockedApps
                    .map { apps ->
                        apps.filter { it.blocked && it.packageName.isNotBlank() }
                            .associate { it.packageName to it.name }
                    }
                    .distinctUntilChanged(),
                repository.preferences
                    .map { it.blockerMasterEnabled }
                    .distinctUntilChanged(),
                localState
                    .map { state ->
                        val t = state.timer
                        t.mode == TimerMode.FOCUS && t.isRunning && !t.isEmergencyPaused && !t.isMandatoryMidSessionBreak
                    }
                    .distinctUntilChanged()
            ) { blockedMap, masterEnabled, focusRunning ->
                Triple(masterEnabled && focusRunning, blockedMap, "")
            }
                .distinctUntilChanged()
                .collect { (active, blockedMap, _) ->
                    FocusBlockerPrefs.updateBlockingState(
                        context = appContext,
                        active = active,
                        blockedPackages = blockedMap,
                        remainingLabel = ""
                    )
                }
        }
    }

    private val dbCombinedFlow = combine(
        repository.studyBlocks,
        repository.tasks,
        repository.assignments,
        repository.smartGoals,
        repository.blockedApps
    ) { blocks, tasks, assignments, goals, apps ->
        val todayDayName = StudySyncUtils.todayShortDayName()
        val todayBlocks = blocks.filter { it.day == todayDayName }.sortedBy { it.startTime }
        val dashboardTasks = tasks.filter { it.showOnDashboard }
        val completedHoursByDay = StudySyncUtils.DAYS_OF_WEEK.map { day ->
            blocks
                .filter { it.day == day && it.completed }
                .sumOf { StudySyncUtils.durationHours(it.startTime, it.endTime).toDouble() }
                .toFloat()
                .round1()
        }
        val completedTodayBlockHours = todayBlocks
            .filter { it.completed }
            .sumOf { StudySyncUtils.durationHours(it.startTime, it.endTime).toDouble() }

        DbSnapshot(
            blocks = blocks,
            tasks = tasks,
            assignments = assignments,
            goals = goals,
            apps = apps,
            todayBlocks = todayBlocks,
            dashboardTasks = dashboardTasks,
            pendingTasksCount = tasks.count { !it.completed },
            dashboardCompletedTasks = dashboardTasks.count { it.completed },
            dashboardTotalTasks = dashboardTasks.size,
            completedTodayBlockHours = completedTodayBlockHours,
            completedTodayBlocksCount = todayBlocks.count { it.completed },
            completedHoursByDay = completedHoursByDay,
            activeBlockedAppsCount = apps.count { it.blocked }
        )
    }

    val uiState: StateFlow<StudySyncUiState> = combine(
        dbCombinedFlow,
        repository.preferences,
        localState
    ) { db, prefs, local ->
        val effectiveTimer = if (!local.timer.hasStarted && !local.timer.isRunning && !local.timer.isMandatoryMidSessionBreak) {
            val expectedTotal = durationForMode(local.timer.mode, prefs) * 60
            local.timer.copy(
                remainingSeconds = expectedTotal,
                totalSecondsForMode = expectedTotal
            )
        } else {
            local.timer
        }
        val todayEpoch = StudySyncUtils.currentLocalEpochDay()
        val todayFocusMinutes = if (prefs.todayLoggedEpochDay == todayEpoch) {
            prefs.todayLoggedLevelMinutes
        } else {
            0
        }
        val todayHours = (((db.completedTodayBlockHours + todayFocusMinutes / 60.0) * 10.0).roundToInt() / 10.0).toFloat()
        val todayIdx = StudySyncUtils.todayDayIndex()
        val weeklyHours = db.completedHoursByDay.mapIndexed { idx, blockHours ->
            if (idx == todayIdx) todayHours else blockHours
        }

        val hasAnyProgress = db.dashboardCompletedTasks > 0 ||
            db.completedTodayBlocksCount > 0 ||
            prefs.focusSessionsCompleted > 0
        val prodScore = if (!hasAnyProgress) {
            0
        } else {
            val taskRatio = if (db.dashboardTotalTasks > 0) {
                db.dashboardCompletedTasks.toFloat() / db.dashboardTotalTasks
            } else {
                0f
            }
            val schedRatio = if (db.todayBlocks.isNotEmpty()) {
                db.completedTodayBlocksCount.toFloat() / db.todayBlocks.size
            } else {
                0f
            }
            val focusRatio = min(1f, prefs.focusSessionsCompleted / 4f)
            when {
                db.dashboardTotalTasks > 0 && db.todayBlocks.isNotEmpty() ->
                    ((taskRatio * 0.4f + schedRatio * 0.35f + focusRatio * 0.25f) * 100f).roundToInt()
                db.dashboardTotalTasks > 0 ->
                    ((taskRatio * 0.6f + focusRatio * 0.4f) * 100f).roundToInt()
                db.todayBlocks.isNotEmpty() ->
                    ((schedRatio * 0.6f + focusRatio * 0.4f) * 100f).roundToInt()
                else ->
                    (focusRatio * 100f).roundToInt()
            }.coerceIn(0, 100)
        }

        StudySyncUiState(
            isLoading = !local.seeded,
            studyBlocks = db.blocks,
            tasks = db.tasks,
            assignments = db.assignments,
            smartGoals = db.goals,
            blockedApps = db.apps,
            preferences = prefs,
            timer = effectiveTimer,
            audio = local.audio,
            isAccessibilityBlockerEnabled = local.isAccessibilityBlockerEnabled,
            isNotificationsEnabled = local.isNotificationsEnabled,
            blockedAttemptAppName = local.blockedAttemptAppName,
            searchQuery = local.searchQuery,
            selectedPlannerDay = local.selectedPlannerDay,
            isWeeklyPlannerView = local.isWeeklyPlannerView,
            selectedTaskCategory = local.selectedTaskCategory,
            selectedTaskStatus = local.selectedTaskStatus,
            analyticsTimeframe = local.analyticsTimeframe,
            settingsBannerMessage = local.settingsBannerMessage,
            levelingBannerMessage = local.levelingBannerMessage,
            todayBlocks = db.todayBlocks,
            dashboardTasks = db.dashboardTasks,
            pendingTasksCount = db.pendingTasksCount,
            dashboardCompletedTasks = db.dashboardCompletedTasks,
            dashboardTotalTasks = db.dashboardTotalTasks,
            todayStudyHours = todayHours,
            weeklyHoursByDay = weeklyHours,
            productivityScorePercent = prodScore,
            activeBlockedAppsCount = db.activeBlockedAppsCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(3_000L),
        initialValue = StudySyncUiState()
    )

    private fun durationForMode(mode: TimerMode, prefs: UserPreferences): Int = when (mode) {
        TimerMode.FOCUS -> prefs.focusMinutes
        TimerMode.SHORT_BREAK -> prefs.mandatoryBreakMinutes
        TimerMode.LONG_BREAK -> prefs.longBreakMinutes
    }

    fun refreshAccessibilityStatus() {
        val blockerEnabled = FocusBlockerPrefs.isAccessibilityServiceEnabled(appContext)
        val notificationsEnabled = StudySyncNotificationHelper.hasNotificationPermission(appContext)
        localState.update {
            it.copy(
                isAccessibilityBlockerEnabled = blockerEnabled,
                isNotificationsEnabled = notificationsEnabled
            )
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                repository.syncDailyLevelRollover(StudySyncUtils.currentLocalEpochDay())
            }
        }
    }

    fun sendTestPopupNotification() {
        val sent = StudySyncNotificationHelper.notifyTestPopup(appContext)
        viewModelScope.launch {
            localState.update {
                it.copy(
                    isNotificationsEnabled = StudySyncNotificationHelper.hasNotificationPermission(appContext),
                    settingsBannerMessage = if (sent) {
                        "Test pop-up notification sent to your phone screen!"
                    } else {
                        "Please allow StudySync notifications first so pop-ups can appear on your screen."
                    }
                )
            }
            delay(3500L)
            localState.update { it.copy(settingsBannerMessage = null) }
        }
    }

    fun scheduleQuickStudyReminder(delayMinutes: Int) {
        val safeMins = delayMinutes.coerceIn(1, 180)
        val hasPerm = StudySyncNotificationHelper.hasNotificationPermission(appContext)
        val scheduled = if (hasPerm) {
            val targetMin = uiState.value.preferences.currentDayTargetMinutes
            StudySyncNotificationHelper.scheduleReminderNotification(
                context = appContext,
                delayMillis = safeMins * 60_000L,
                title = "Time to Focus! (${targetMin}m Target)",
                body = "Your scheduled StudySync reminder is here. Tap to jump right into your ${targetMin}-minute focus session."
            )
        } else {
            false
        }
        viewModelScope.launch {
            localState.update {
                it.copy(
                    isNotificationsEnabled = hasPerm,
                    settingsBannerMessage = if (scheduled) {
                        "Study reminder pop-up scheduled for $safeMins ${if (safeMins == 1) "minute" else "minutes"} from now!"
                    } else {
                        "Enable notifications first to schedule main-screen study reminders."
                    }
                )
            }
            delay(3500L)
            localState.update { it.copy(settingsBannerMessage = null) }
        }
    }

    fun onBlockedAppIntercepted(appName: String) {
        localState.update { it.copy(blockedAttemptAppName = appName) }
    }

    fun dismissBlockedAppDialog() {
        localState.update { it.copy(blockedAttemptAppName = null) }
    }

    fun syncGoogleDisplayName(googleName: String?) {
        if (!googleName.isNullOrBlank()) {
            viewModelScope.launch {
                repository.updateDisplayNameIfDefault(googleName)
            }
        }
    }

    // Search & Filters
    fun setSearchQuery(query: String) = localState.update { it.copy(searchQuery = query) }
    fun selectPlannerDay(day: String) = localState.update { it.copy(selectedPlannerDay = day) }
    fun setWeeklyPlannerView(isWeekly: Boolean) = localState.update { it.copy(isWeeklyPlannerView = isWeekly) }
    fun selectTaskCategory(category: String) = localState.update { it.copy(selectedTaskCategory = category) }
    fun selectTaskStatus(status: String) = localState.update { it.copy(selectedTaskStatus = status) }
    fun setAnalyticsTimeframe(timeframe: String) = localState.update { it.copy(analyticsTimeframe = timeframe) }

    // Focus Audio Controls
    fun selectAudioTrack(track: FocusSoundTrack) {
        localState.update { it.copy(audio = it.audio.copy(selectedTrack = track)) }
        if (localState.value.audio.isPlaying) {
            audioEngine.selectTrack(track)
        } else {
            audioEngine.play(track, localState.value.audio.volume)
            localState.update { it.copy(audio = it.audio.copy(isPlaying = true)) }
        }
    }

    fun toggleAudioPlayback() {
        val current = localState.value.audio
        if (current.isPlaying) {
            audioEngine.stop()
            localState.update { it.copy(audio = it.audio.copy(isPlaying = false)) }
        } else {
            audioEngine.play(current.selectedTrack, current.volume)
            localState.update { it.copy(audio = it.audio.copy(isPlaying = true)) }
        }
    }

    fun setAudioVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        audioEngine.setVolume(clamped)
        localState.update { it.copy(audio = it.audio.copy(volume = clamped)) }
    }

    // Study Blocks (Dashboard + Study Planner)
    fun toggleStudyBlockCompletion(block: StudyBlockEntity) {
        viewModelScope.launch {
            repository.upsertStudyBlock(block.copy(completed = !block.completed))
        }
    }

    fun validateStudySession(
        editId: String?,
        day: String,
        startTime: String,
        endTime: String
    ): String? {
        val sMin = StudySyncUtils.toMinutes(startTime)
        val eMin = StudySyncUtils.toMinutes(endTime)
        if (eMin <= sMin) {
            return "End time must be after start time."
        }
        val overlap = uiState.value.studyBlocks.firstOrNull { existing ->
            existing.id != editId &&
                existing.day == day &&
                sMin < StudySyncUtils.toMinutes(existing.endTime) &&
                eMin > StudySyncUtils.toMinutes(existing.startTime)
        }
        if (overlap != null) {
            return "Schedule conflict with \"${overlap.title}\" (${StudySyncUtils.formatTime12(overlap.startTime)} – ${StudySyncUtils.formatTime12(overlap.endTime)}). Choose another time."
        }
        return null
    }

    fun saveStudyBlock(
        editId: String?,
        title: String,
        description: String,
        day: String,
        startTime: String,
        endTime: String,
        category: String
    ) {
        viewModelScope.launch {
            val existing = editId?.let { id -> uiState.value.studyBlocks.firstOrNull { it.id == id } }
            val entity = StudyBlockEntity(
                id = editId ?: "sp-${System.currentTimeMillis()}",
                title = title.trim(),
                description = description.trim(),
                day = day,
                startTime = startTime,
                endTime = endTime,
                category = category,
                completed = existing?.completed ?: false
            )
            repository.upsertStudyBlock(entity)
            localState.update { it.copy(selectedPlannerDay = day) }
            if (uiState.value.preferences.studyBlockReminders) {
                scheduleBlockReminderIfUpcoming(entity)
            }
        }
    }

    private fun scheduleBlockReminderIfUpcoming(block: StudyBlockEntity) {
        val cal = Calendar.getInstance()
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val startMins = StudySyncUtils.toMinutes(block.startTime)
        val notifyAtMins = (startMins - 10).coerceAtLeast(nowMins + 1)
        val delayMins = notifyAtMins - nowMins
        if (delayMins in 1..(12 * 60)) {
            StudySyncNotificationHelper.scheduleReminderNotification(
                context = appContext,
                delayMillis = delayMins * 60_000L,
                title = "Upcoming Study Session: ${block.title}",
                body = "Starts at ${StudySyncUtils.formatTime12(block.startTime)} (${block.category}). Get ready to focus!"
            )
        }
    }

    fun deleteStudyBlock(id: String) {
        viewModelScope.launch { repository.deleteStudyBlock(id) }
    }

    // Tasks (Dashboard + My Tasks)
    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            repository.upsertTask(task.copy(completed = !task.completed))
        }
    }

    fun addTask(
        title: String,
        description: String,
        category: String,
        subject: String,
        priority: String,
        due: String,
        showOnDashboard: Boolean = true
    ) {
        viewModelScope.launch {
            repository.upsertTask(
                TaskEntity(
                    id = "t-${System.currentTimeMillis()}",
                    title = title.trim(),
                    description = description.trim(),
                    subject = subject.trim().ifEmpty { "General" },
                    category = category,
                    priority = priority,
                    due = due.trim().ifEmpty { "Today" },
                    completed = false,
                    showOnDashboard = showOnDashboard
                )
            )
        }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    // Assignments
    fun addAssignment(title: String, course: String, weight: String, due: String) {
        viewModelScope.launch {
            val trimmedTitle = title.trim()
            val trimmedCourse = course.trim().ifEmpty { "CS 301" }
            val trimmedDue = due.trim().ifEmpty { "Dec 14, 11:59 PM" }
            repository.upsertAssignment(
                AssignmentEntity(
                    id = "a-${System.currentTimeMillis()}",
                    title = trimmedTitle,
                    course = trimmedCourse,
                    weight = weight.trim().ifEmpty { "10%" },
                    due = trimmedDue,
                    status = "Not Started"
                )
            )
            if (uiState.value.preferences.deadlineAlerts) {
                StudySyncNotificationHelper.showHeadsUpNotification(
                    context = appContext,
                    title = "Deadline Alert Set: $trimmedTitle",
                    body = "$trimmedCourse · Due $trimmedDue. StudySync will keep this deadline on your radar.",
                    channelId = StudySyncNotificationHelper.CHANNEL_STUDY_REMINDERS,
                    notificationId = (System.currentTimeMillis() % 10_000L).toInt() + 4000
                )
            }
        }
    }

    fun cycleAssignmentStatus(assignment: AssignmentEntity) {
        val order = listOf("Not Started", "In Progress", "Submitted")
        val next = order[(order.indexOf(assignment.status) + 1) % order.size]
        viewModelScope.launch {
            repository.upsertAssignment(assignment.copy(status = next))
        }
    }

    fun deleteAssignment(id: String) {
        viewModelScope.launch { repository.deleteAssignment(id) }
    }

    // SMART Goals
    fun addSmartGoal(title: String, targetUnits: Int, targetDate: String, why: String) {
        viewModelScope.launch {
            repository.upsertGoal(
                SmartGoalEntity(
                    id = "g-${System.currentTimeMillis()}",
                    title = title.trim(),
                    why = why.trim().ifEmpty { "Academic milestone" },
                    currentProgress = 0,
                    targetUnits = targetUnits.coerceAtLeast(1),
                    targetDate = targetDate.trim().ifEmpty { "Dec 18, 2026" },
                    subject = "Academic Goal"
                )
            )
        }
    }

    fun adjustGoalProgress(goal: SmartGoalEntity, delta: Int) {
        val updated = (goal.currentProgress + delta).coerceIn(0, goal.targetUnits)
        viewModelScope.launch {
            repository.upsertGoal(goal.copy(currentProgress = updated))
        }
    }

    fun deleteGoal(id: String) {
        viewModelScope.launch { repository.deleteGoal(id) }
    }

    // Focus Timer Engine (with Adjustable Time, Automatic 30m/60m -> 5m/10m Breaks, Leveling, and Emergency Pause)
    fun switchTimerMode(mode: TimerMode) {
        timerJob?.cancel()
        emergencyPauseJob?.cancel()
        val prefs = uiState.value.preferences
        val seconds = durationForMode(mode, prefs) * 60
        localState.update {
            it.copy(
                timer = it.timer.copy(
                    mode = mode,
                    remainingSeconds = seconds,
                    totalSecondsForMode = seconds,
                    isRunning = false,
                    hasStarted = false,
                    showCompletionBanner = false,
                    focusSecondsSinceLastBreak = 0,
                    focusSecondsSinceHourlyRefresh = 0,
                    isMandatoryMidSessionBreak = false,
                    isHourlyRefreshPeriod = false,
                    hourlyRefreshCountCompleted = 0,
                    pausedFocusRemainingSeconds = 0,
                    isEmergencyPaused = false,
                    emergencyPauseRemainingSeconds = 0,
                    emergencyPauseReason = null
                )
            )
        }
    }

    fun toggleTimerRunning(engageDistractionFreeIfConfigured: Boolean = false) {
        val current = uiState.value.timer
        val prefs = uiState.value.preferences
        if (current.isEmergencyPaused) {
            resumeFromEmergencyPause()
            return
        }
        if (current.isHourlyRefreshPeriod && current.isRunning) {
            // Mandatory 10-minute hourly refresh runs continuously and auto-resumes focus
            return
        }
        if (current.isRunning) {
            // In strict mode during active focus, direct pause is guarded — user uses Emergency Pause instead
            if (current.mode == TimerMode.FOCUS && prefs.blockerMasterEnabled && prefs.blockerStrictness == "strict") {
                return
            }
            timerJob?.cancel()
            localState.update {
                it.copy(timer = it.timer.copy(isRunning = false))
            }
        } else {
            val shouldDistractionFree = if (engageDistractionFreeIfConfigured && prefs.distractionFreeOnStart) true else current.distractionFree
            localState.update {
                it.copy(
                    timer = it.timer.copy(
                        isRunning = true,
                        hasStarted = true,
                        showCompletionBanner = false,
                        distractionFree = shouldDistractionFree
                    )
                )
            }
            startCountdownLoop()
        }
    }

    private fun startCountdownLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val stateNow = localState.value.timer
                val prefsNow = uiState.value.preferences
                if (!stateNow.isRunning || stateNow.isEmergencyPaused) break

                if (stateNow.remainingSeconds > 1) {
                    val nextRemaining = stateNow.remainingSeconds - 1
                    val nextSinceBreak = if (stateNow.mode == TimerMode.FOCUS) {
                        stateNow.focusSecondsSinceLastBreak + 1
                    } else {
                        stateNow.focusSecondsSinceLastBreak
                    }
                    val nextSinceHourlyRefresh = if (stateNow.mode == TimerMode.FOCUS) {
                        stateNow.focusSecondsSinceHourlyRefresh + 1
                    } else {
                        stateNow.focusSecondsSinceHourlyRefresh
                    }

                    val hourlyThresholdSec = StudySyncUtils.HOURLY_REFRESH_THRESHOLD_MINUTES * 60
                    val exceedsOneHour = stateNow.totalSecondsForMode > hourlyThresholdSec
                    val breakThresholdSec = prefsNow.breakIntervalMinutes * 60

                    // Priority 1: Mandatory 10-minute refresh period every 60 minutes whenever focus time exceeds 1 hour
                    if (stateNow.mode == TimerMode.FOCUS &&
                        exceedsOneHour &&
                        nextSinceHourlyRefresh >= hourlyThresholdSec &&
                        nextRemaining >= 60
                    ) {
                        val refreshSec = StudySyncUtils.HOURLY_REFRESH_MINUTES * 60
                        val nextRefreshNumber = stateNow.hourlyRefreshCountCompleted + 1
                        localState.update {
                            it.copy(
                                timer = it.timer.copy(
                                    mode = TimerMode.SHORT_BREAK,
                                    remainingSeconds = refreshSec,
                                    totalSecondsForMode = refreshSec,
                                    focusSecondsSinceLastBreak = 0,
                                    focusSecondsSinceHourlyRefresh = 0,
                                    isMandatoryMidSessionBreak = true,
                                    isHourlyRefreshPeriod = true,
                                    hourlyRefreshCountCompleted = nextRefreshNumber,
                                    activeBreakDurationMinutes = StudySyncUtils.HOURLY_REFRESH_MINUTES,
                                    pausedFocusRemainingSeconds = nextRemaining,
                                    pausedFocusTotalSeconds = stateNow.totalSecondsForMode,
                                    isRunning = true,
                                    hasStarted = true
                                )
                            )
                        }
                        StudySyncNotificationHelper.notifyHourlyRefreshStarted(
                            context = appContext,
                            refreshNumber = nextRefreshNumber,
                            remainingFocusLabel = StudySyncUtils.formatCountdown(nextRemaining)
                        )
                    } else if (stateNow.mode == TimerMode.FOCUS &&
                        prefsNow.enforceAutoBreaks &&
                        nextSinceBreak >= breakThresholdSec &&
                        nextRemaining >= 60
                    ) {
                        // Priority 2: User-configured optional short recharge break (every 30m or 60m)
                        val breakSec = prefsNow.mandatoryBreakMinutes * 60
                        localState.update {
                            it.copy(
                                timer = it.timer.copy(
                                    mode = TimerMode.SHORT_BREAK,
                                    remainingSeconds = breakSec,
                                    totalSecondsForMode = breakSec,
                                    focusSecondsSinceLastBreak = 0,
                                    focusSecondsSinceHourlyRefresh = nextSinceHourlyRefresh,
                                    isMandatoryMidSessionBreak = true,
                                    isHourlyRefreshPeriod = false,
                                    activeBreakDurationMinutes = prefsNow.mandatoryBreakMinutes,
                                    pausedFocusRemainingSeconds = nextRemaining,
                                    pausedFocusTotalSeconds = stateNow.totalSecondsForMode,
                                    isRunning = true,
                                    hasStarted = true
                                )
                            )
                        }
                        StudySyncNotificationHelper.notifyScheduledBreakStarted(
                            context = appContext,
                            breakMinutes = prefsNow.mandatoryBreakMinutes,
                            intervalMinutes = prefsNow.breakIntervalMinutes
                        )
                    } else {
                        localState.update {
                            it.copy(
                                timer = it.timer.copy(
                                    remainingSeconds = nextRemaining,
                                    focusSecondsSinceLastBreak = nextSinceBreak,
                                    focusSecondsSinceHourlyRefresh = nextSinceHourlyRefresh
                                )
                            )
                        }
                    }
                } else {
                    handleTimerFinished()
                    break
                }
            }
        }
    }

    fun triggerEmergencyPause(reason: String) {
        val current = localState.value.timer
        if (!current.hasStarted || current.mode != TimerMode.FOCUS || current.isEmergencyPaused) return

        timerJob?.cancel()
        emergencyPauseJob?.cancel()

        val pauseDurationSec = (uiState.value.preferences.emergencyPauseDurationMinutes * 60).coerceAtLeast(60)
        localState.update {
            it.copy(
                timer = it.timer.copy(
                    isRunning = false,
                    isEmergencyPaused = true,
                    emergencyPauseRemainingSeconds = pauseDurationSec,
                    emergencyPauseReason = reason,
                    emergencyPausesUsedInSession = it.timer.emergencyPausesUsedInSession + 1,
                    distractionFree = false
                )
            )
        }

        emergencyPauseJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val now = localState.value.timer
                if (!now.isEmergencyPaused) break
                if (now.emergencyPauseRemainingSeconds > 1) {
                    localState.update {
                        it.copy(
                            timer = it.timer.copy(
                                emergencyPauseRemainingSeconds = now.emergencyPauseRemainingSeconds - 1
                            )
                        )
                    }
                } else {
                    StudySyncNotificationHelper.notifyEmergencyPauseEnded(appContext)
                    resumeFromEmergencyPause()
                    break
                }
            }
        }
    }

    fun resumeFromEmergencyPause() {
        emergencyPauseJob?.cancel()
        val current = localState.value.timer
        if (!current.isEmergencyPaused) return
        localState.update {
            it.copy(
                timer = it.timer.copy(
                    isEmergencyPaused = false,
                    emergencyPauseRemainingSeconds = 0,
                    emergencyPauseReason = null,
                    isRunning = true
                )
            )
        }
        startCountdownLoop()
    }

    fun resumeFocusAfterMandatoryBreak(userInitiated: Boolean = true) {
        val current = localState.value.timer
        if (!current.isMandatoryMidSessionBreak) return
        if (userInitiated && current.isHourlyRefreshPeriod) return
        timerJob?.cancel()
        val resumeRemaining = current.pausedFocusRemainingSeconds.coerceAtLeast(60)
        val resumeTotal = current.pausedFocusTotalSeconds.coerceAtLeast(resumeRemaining)
        localState.update {
            it.copy(
                timer = it.timer.copy(
                    mode = TimerMode.FOCUS,
                    remainingSeconds = resumeRemaining,
                    totalSecondsForMode = resumeTotal,
                    isMandatoryMidSessionBreak = false,
                    isHourlyRefreshPeriod = false,
                    pausedFocusRemainingSeconds = 0,
                    focusSecondsSinceLastBreak = 0,
                    focusSecondsSinceHourlyRefresh = if (current.isHourlyRefreshPeriod) 0 else current.focusSecondsSinceHourlyRefresh,
                    isRunning = true,
                    hasStarted = true
                )
            )
        }
        if (!userInitiated) {
            StudySyncNotificationHelper.notifyFocusResumed(
                context = appContext,
                remainingFocusLabel = StudySyncUtils.formatCountdown(resumeRemaining)
            )
        }
        startCountdownLoop()
    }

    private suspend fun handleTimerFinished() {
        val prefs = uiState.value.preferences
        val finishedState = localState.value.timer

        // If finishing a mid-session mandatory recharge/hourly refresh break, seamlessly resume focus!
        if (finishedState.isMandatoryMidSessionBreak) {
            resumeFocusAfterMandatoryBreak(userInitiated = false)
            return
        }

        if (finishedState.mode == TimerMode.FOCUS) {
            val completedDuration = (finishedState.totalSecondsForMode / 60).coerceAtLeast(1)
            val completionResult = repository.recordFocusSessionCompleted(
                durationMinutes = completedDuration,
                todayEpochDay = StudySyncUtils.currentLocalEpochDay()
            )
            StudySyncNotificationHelper.notifyFocusCompleted(
                context = appContext,
                completedMinutes = completedDuration,
                newLevel = completionResult.newLevel,
                xpEarned = completionResult.xpEarned,
                nextTargetMinutes = completionResult.nextFocusMinutes
            )

            if (prefs.autoStartBreaks) {
                val nextBreak = if (completionResult.sessionsCompleted % prefs.longBreakAfter.coerceAtLeast(2) == 0) {
                    TimerMode.LONG_BREAK
                } else {
                    TimerMode.SHORT_BREAK
                }
                val breakSeconds = durationForMode(nextBreak, prefs) * 60
                localState.update {
                    it.copy(
                        timer = it.timer.copy(
                            mode = nextBreak,
                            remainingSeconds = breakSeconds,
                            totalSecondsForMode = breakSeconds,
                            isRunning = false,
                            hasStarted = false,
                            showCompletionBanner = true,
                            lastCompletionResult = completionResult,
                            focusSecondsSinceLastBreak = 0,
                            focusSecondsSinceHourlyRefresh = 0,
                            isHourlyRefreshPeriod = false,
                            hourlyRefreshCountCompleted = 0,
                            emergencyPausesUsedInSession = 0,
                            distractionFree = false
                        )
                    )
                }
                return
            }

            val nextFocusSec = completionResult.nextFocusMinutes * 60
            localState.update {
                it.copy(
                    timer = it.timer.copy(
                        remainingSeconds = nextFocusSec,
                        totalSecondsForMode = nextFocusSec,
                        isRunning = false,
                        hasStarted = false,
                        showCompletionBanner = true,
                        lastCompletionResult = completionResult,
                        focusSecondsSinceLastBreak = 0,
                        focusSecondsSinceHourlyRefresh = 0,
                        isHourlyRefreshPeriod = false,
                        hourlyRefreshCountCompleted = 0,
                        emergencyPausesUsedInSession = 0,
                        distractionFree = false
                    )
                )
            }
            return
        }

        // Break finished -> back to Focus with updated leveled duration
        val resetSec = prefs.focusMinutes * 60
        localState.update {
            it.copy(
                timer = it.timer.copy(
                    mode = TimerMode.FOCUS,
                    remainingSeconds = resetSec,
                    totalSecondsForMode = resetSec,
                    isRunning = false,
                    hasStarted = false,
                    showCompletionBanner = false,
                    focusSecondsSinceLastBreak = 0,
                    focusSecondsSinceHourlyRefresh = 0,
                    isHourlyRefreshPeriod = false,
                    hourlyRefreshCountCompleted = 0
                )
            )
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        emergencyPauseJob?.cancel()
        val mode = localState.value.timer.mode
        val resetMode = if (localState.value.timer.isMandatoryMidSessionBreak) TimerMode.FOCUS else mode
        val seconds = durationForMode(resetMode, uiState.value.preferences) * 60
        localState.update {
            it.copy(
                timer = it.timer.copy(
                    mode = resetMode,
                    remainingSeconds = seconds,
                    totalSecondsForMode = seconds,
                    isRunning = false,
                    hasStarted = false,
                    showCompletionBanner = false,
                    focusSecondsSinceLastBreak = 0,
                    focusSecondsSinceHourlyRefresh = 0,
                    isMandatoryMidSessionBreak = false,
                    isHourlyRefreshPeriod = false,
                    hourlyRefreshCountCompleted = 0,
                    pausedFocusRemainingSeconds = 0,
                    isEmergencyPaused = false,
                    emergencyPauseRemainingSeconds = 0,
                    emergencyPauseReason = null,
                    emergencyPausesUsedInSession = 0
                )
            )
        }
    }

    fun skipTimerSession() {
        val currentState = localState.value.timer
        if (currentState.isHourlyRefreshPeriod) {
            return
        }
        if (currentState.isMandatoryMidSessionBreak) {
            resumeFocusAfterMandatoryBreak(userInitiated = true)
            return
        }
        val prefs = uiState.value.preferences
        val nextMode = if (currentState.mode == TimerMode.FOCUS) {
            if ((prefs.focusSessionsCompleted + 1) % prefs.longBreakAfter.coerceAtLeast(2) == 0) {
                TimerMode.LONG_BREAK
            } else {
                TimerMode.SHORT_BREAK
            }
        } else {
            TimerMode.FOCUS
        }
        switchTimerMode(nextMode)
    }

    fun startRecommendedBreak() {
        val prefs = uiState.value.preferences
        val nextMode = if (prefs.focusSessionsCompleted % prefs.longBreakAfter.coerceAtLeast(2) == 0) {
            TimerMode.LONG_BREAK
        } else {
            TimerMode.SHORT_BREAK
        }
        switchTimerMode(nextMode)
        toggleTimerRunning(engageDistractionFreeIfConfigured = false)
    }

    fun setFocusSubject(subject: String) = localState.update {
        it.copy(timer = it.timer.copy(focusSubject = subject))
    }

    fun setFocusTaskLabel(taskLabel: String) = localState.update {
        it.copy(timer = it.timer.copy(focusTaskLabel = taskLabel))
    }

    fun toggleDistractionFree() = localState.update {
        it.copy(timer = it.timer.copy(distractionFree = !it.timer.distractionFree))
    }

    fun adjustFocusDurationMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(5, 360)
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            repository.updateFocusDurations(clamped, prefs.mandatoryBreakMinutes, prefs.longBreakMinutes)
        }
        val timerNow = localState.value.timer
        if (timerNow.mode == TimerMode.FOCUS && !timerNow.isRunning) {
            val sec = clamped * 60
            localState.update {
                it.copy(
                    timer = it.timer.copy(
                        remainingSeconds = sec,
                        totalSecondsForMode = sec,
                        hasStarted = false
                    )
                )
            }
        }
    }

    fun updateFocusDurations(focus: Int, shortBreak: Int, longBreak: Int) {
        viewModelScope.launch {
            repository.updateFocusDurations(focus, shortBreak, longBreak)
        }
    }

    fun updateBreakCadence(intervalMinutes: Int, breakMinutes: Int, enforceAutoBreaks: Boolean) {
        viewModelScope.launch {
            repository.updateBreakCadence(intervalMinutes, breakMinutes, enforceAutoBreaks)
        }
    }

    fun updateAdaptiveLeveling(enabled: Boolean, incrementMinutes: Int = 5) {
        viewModelScope.launch {
            repository.updateAdaptiveLeveling(enabled, incrementMinutes)
        }
    }

    fun syncDailyLevelingPlanLive(
        day1Minutes: Int,
        dailyIncrementMinutes: Int,
        maxCapMinutes: Int
    ) {
        val safeDay1 = day1Minutes.coerceIn(5, 180)
        val safeInc = dailyIncrementMinutes.coerceIn(1, 30)
        val safeCap = maxCapMinutes.coerceIn(safeDay1, 360)
        val effectiveLevel = uiState.value.preferences.level.coerceAtLeast(1)
        val targetToday = (safeDay1 + (effectiveLevel - 1) * safeInc).coerceIn(5, safeCap)

        val timerNow = localState.value.timer
        if (!timerNow.isRunning && !timerNow.isEmergencyPaused) {
            val sec = targetToday * 60
            localState.update {
                it.copy(
                    timer = it.timer.copy(
                        mode = TimerMode.FOCUS,
                        remainingSeconds = sec,
                        totalSecondsForMode = sec,
                        hasStarted = false,
                        isMandatoryMidSessionBreak = false
                    )
                )
            }
        }

        viewModelScope.launch {
            repository.configureDailyLevelingPlan(
                day1Minutes = safeDay1,
                dailyIncrementMinutes = safeInc,
                maxCapMinutes = safeCap,
                todayEpochDay = StudySyncUtils.currentLocalEpochDay(),
                resetToDayOne = false
            )
        }
    }

    fun configureDailyLevelingPlan(
        day1Minutes: Int,
        dailyIncrementMinutes: Int,
        maxCapMinutes: Int,
        resetToDayOne: Boolean
    ) {
        val safeDay1 = day1Minutes.coerceIn(5, 180)
        val safeInc = dailyIncrementMinutes.coerceIn(1, 30)
        val safeCap = maxCapMinutes.coerceIn(safeDay1, 360)
        val effectiveLevel = if (resetToDayOne) 1 else uiState.value.preferences.level.coerceAtLeast(1)
        val targetToday = (safeDay1 + (effectiveLevel - 1) * safeInc).coerceIn(5, safeCap)

        val timerNow = localState.value.timer
        if (!timerNow.isRunning && !timerNow.isEmergencyPaused) {
            val sec = targetToday * 60
            localState.update {
                it.copy(
                    timer = it.timer.copy(
                        mode = TimerMode.FOCUS,
                        remainingSeconds = sec,
                        totalSecondsForMode = sec,
                        hasStarted = false,
                        isMandatoryMidSessionBreak = false
                    )
                )
            }
        }

        viewModelScope.launch {
            repository.configureDailyLevelingPlan(
                day1Minutes = safeDay1,
                dailyIncrementMinutes = safeInc,
                maxCapMinutes = safeCap,
                todayEpochDay = StudySyncUtils.currentLocalEpochDay(),
                resetToDayOne = resetToDayOne
            )
            val msg = if (resetToDayOne) {
                "Level plan started! Day 1 set to ${safeDay1}m (+${safeInc}m each day)."
            } else {
                "Level plan updated! Today's Level $effectiveLevel target is ${targetToday}m (+${safeInc}m/day)."
            }
            localState.update { it.copy(levelingBannerMessage = msg) }
            delay(3500L)
            localState.update { it.copy(levelingBannerMessage = null) }
        }
    }

    fun completeTodayLevel() {
        viewModelScope.launch {
            val res = repository.completeCurrentDayLevel(StudySyncUtils.currentLocalEpochDay())
            val nextSec = res.nextFocusMinutes * 60
            if (!localState.value.timer.isRunning) {
                localState.update {
                    it.copy(
                        timer = it.timer.copy(
                            mode = TimerMode.FOCUS,
                            remainingSeconds = nextSec,
                            totalSecondsForMode = nextSec,
                            hasStarted = false
                        )
                    )
                }
            }
            localState.update {
                it.copy(
                    levelingBannerMessage = "Level ${res.newLevel} unlocked! +${res.xpEarned} XP · Next target: ${res.nextFocusMinutes}m."
                )
            }
            delay(4000L)
            localState.update { it.copy(levelingBannerMessage = null) }
        }
    }

    fun prepareFocusForMinutes(targetMinutes: Int) {
        val clamped = targetMinutes.coerceIn(5, 360)
        timerJob?.cancel()
        emergencyPauseJob?.cancel()
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            repository.updateFocusDurations(clamped, prefs.mandatoryBreakMinutes, prefs.longBreakMinutes)
        }
        val sec = clamped * 60
        localState.update {
            it.copy(
                timer = it.timer.copy(
                    mode = TimerMode.FOCUS,
                    remainingSeconds = sec,
                    totalSecondsForMode = sec,
                    isRunning = false,
                    hasStarted = false,
                    showCompletionBanner = false,
                    focusSecondsSinceLastBreak = 0,
                    focusSecondsSinceHourlyRefresh = 0,
                    isMandatoryMidSessionBreak = false,
                    isHourlyRefreshPeriod = false,
                    hourlyRefreshCountCompleted = 0,
                    isEmergencyPaused = false,
                    emergencyPauseRemainingSeconds = 0
                )
            )
        }
    }

    fun dismissLevelingBanner() = localState.update { it.copy(levelingBannerMessage = null) }

    // Settings & Blocker
    fun toggleBlockedApp(app: BlockedAppEntity) {
        viewModelScope.launch {
            repository.upsertBlockedApp(app.copy(blocked = !app.blocked))
        }
    }

    fun removeBlockedApp(id: String) {
        viewModelScope.launch { repository.deleteBlockedApp(id) }
    }

    fun addBlockedApp(rawInput: String, category: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        val domain = if (trimmed.contains(".")) {
            trimmed.lowercase()
        } else {
            trimmed.lowercase().replace(Regex("\\s+"), "") + ".app"
        }
        val resolvedPkg = FocusBlockerPrefs.resolvePackageName(trimmed)
        viewModelScope.launch {
            repository.upsertBlockedApp(
                BlockedAppEntity(
                    id = "app-${System.currentTimeMillis()}",
                    name = trimmed,
                    domain = domain,
                    category = category,
                    blocked = true,
                    packageName = resolvedPkg
                )
            )
        }
    }

    fun savePreferences(updated: UserPreferences) {
        viewModelScope.launch {
            repository.savePreferences(updated)
            localState.update {
                it.copy(settingsBannerMessage = "Preferences updated for your next Focus Mode session.")
            }
            delay(3500L)
            localState.update { it.copy(settingsBannerMessage = null) }
        }
    }

    fun resetAllData() {
        timerJob?.cancel()
        emergencyPauseJob?.cancel()
        audioEngine.stop()
        viewModelScope.launch {
            repository.resetAllData()
            localState.update {
                LocalScreenState(
                    seeded = true,
                    isAccessibilityBlockerEnabled = FocusBlockerPrefs.isAccessibilityServiceEnabled(appContext),
                    isNotificationsEnabled = StudySyncNotificationHelper.hasNotificationPermission(appContext),
                    settingsBannerMessage = "Study data and preferences restored to defaults."
                )
            }
            delay(3500L)
            localState.update { it.copy(settingsBannerMessage = null) }
        }
    }

    fun dismissSettingsBanner() = localState.update { it.copy(settingsBannerMessage = null) }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        emergencyPauseJob?.cancel()
        audioEngine.release()
        FocusBlockerPrefs.updateBlockingState(appContext, false, emptyMap(), "")
    }
}

private data class DbSnapshot(
    val blocks: List<StudyBlockEntity>,
    val tasks: List<TaskEntity>,
    val assignments: List<AssignmentEntity>,
    val goals: List<SmartGoalEntity>,
    val apps: List<BlockedAppEntity>,
    val todayBlocks: List<StudyBlockEntity>,
    val dashboardTasks: List<TaskEntity>,
    val pendingTasksCount: Int,
    val dashboardCompletedTasks: Int,
    val dashboardTotalTasks: Int,
    val completedTodayBlockHours: Double,
    val completedTodayBlocksCount: Int,
    val completedHoursByDay: List<Float>,
    val activeBlockedAppsCount: Int
)
