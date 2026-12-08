package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studySyncDataStore: DataStore<Preferences> by preferencesDataStore(name = "studysync_prefs")

data class UserPreferences(
    val displayName: String = "Student",
    val majorAndYear: String = "General Studies",
    val sidebarSubtitle: String = "Ready to focus",
    val dailyStudyTargetHours: Float = 4.0f,
    val blockerMasterEnabled: Boolean = true,
    val blockerStrictness: String = "strict",
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val longBreakAfter: Int = 4,
    val autoStartBreaks: Boolean = true,
    val distractionFreeOnStart: Boolean = true,
    val deadlineAlerts: Boolean = true,
    val studyBlockReminders: Boolean = true,
    val dailyRecap: Boolean = false,
    val focusSessionsCompleted: Int = 0,
    val totalFocusMinutes: Int = 0,
    // Break cadence: take a 5 or 10 min break every 30 or 60 mins
    val breakIntervalMinutes: Int = 30,
    val mandatoryBreakMinutes: Int = 5,
    val enforceAutoBreaks: Boolean = true,
    // Daily Leveling System: Day 1 starting time increments each day like levels
    val level: Int = 1,
    val xp: Int = 0,
    val adaptiveLevelingEnabled: Boolean = true,
    val levelingDay1Minutes: Int = 25,
    val levelIncrementMinutes: Int = 5,
    val levelingCapMinutes: Int = 180,
    val levelingStartEpochDay: Long = 0L,
    val levelingLastCompletedEpochDay: Long = 0L,
    val todayLoggedLevelMinutes: Int = 0,
    val todayLoggedEpochDay: Long = 0L,
    val currentStreak: Int = 0,
    // Emergency pause window
    val emergencyPauseDurationMinutes: Int = 5,
    // Leaderboard privacy toggle
    val visibleOnLeaderboard: Boolean = true
) {
    val xpRequiredForNextLevel: Int
        get() = level * 300

    val xpInCurrentLevel: Int
        get() {
            val prevThreshold = ((level - 1) * level / 2) * 300
            return (xp - prevThreshold).coerceAtLeast(0)
        }

    fun targetMinutesForDayLevel(dayLevel: Int): Int {
        val safeDay = dayLevel.coerceAtLeast(1)
        val effectiveCap = levelingCapMinutes.coerceAtLeast(levelingDay1Minutes)
        return (levelingDay1Minutes + (safeDay - 1) * levelIncrementMinutes)
            .coerceIn(5, effectiveCap)
    }

    val currentDayTargetMinutes: Int
        get() = targetMinutesForDayLevel(level)

    val nextSessionTargetMinutes: Int
        get() = if (adaptiveLevelingEnabled) {
            targetMinutesForDayLevel(level + 1)
        } else {
            focusMinutes
        }
}

data class SessionCompletionResult(
    val newLevel: Int,
    val leveledUp: Boolean,
    val xpEarned: Int,
    val newXp: Int,
    val nextFocusMinutes: Int,
    val totalFocusMinutes: Int,
    val sessionsCompleted: Int,
    val currentStreak: Int
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val MAJOR_YEAR = stringPreferencesKey("major_year")
        val DAILY_TARGET = floatPreferencesKey("daily_target_hours")
        val BLOCKER_ENABLED = booleanPreferencesKey("blocker_master_enabled")
        val BLOCKER_STRICTNESS = stringPreferencesKey("blocker_strictness")
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val SHORT_BREAK_MINUTES = intPreferencesKey("short_break_minutes")
        val LONG_BREAK_MINUTES = intPreferencesKey("long_break_minutes")
        val LONG_BREAK_AFTER = intPreferencesKey("long_break_after")
        val AUTO_START_BREAKS = booleanPreferencesKey("auto_start_breaks")
        val DISTRACTION_FREE_START = booleanPreferencesKey("distraction_free_start")
        val DEADLINE_ALERTS = booleanPreferencesKey("deadline_alerts")
        val BLOCK_REMINDERS = booleanPreferencesKey("study_block_reminders")
        val DAILY_RECAP = booleanPreferencesKey("daily_recap")
        val FOCUS_SESSIONS_COMPLETED = intPreferencesKey("focus_sessions_completed")
        val TOTAL_FOCUS_MINUTES = intPreferencesKey("total_focus_minutes")
        val BREAK_INTERVAL_MINUTES = intPreferencesKey("break_interval_minutes")
        val MANDATORY_BREAK_MINUTES = intPreferencesKey("mandatory_break_minutes")
        val ENFORCE_AUTO_BREAKS = booleanPreferencesKey("enforce_auto_breaks")
        val LEVEL = intPreferencesKey("study_level")
        val XP = intPreferencesKey("study_xp")
        val ADAPTIVE_LEVELING = booleanPreferencesKey("adaptive_leveling_enabled")
        val LEVELING_DAY1_MINUTES = intPreferencesKey("leveling_day1_minutes")
        val LEVEL_INCREMENT_MINUTES = intPreferencesKey("level_increment_minutes")
        val LEVELING_CAP_MINUTES = intPreferencesKey("leveling_cap_minutes")
        val LEVELING_START_EPOCH_DAY = androidx.datastore.preferences.core.longPreferencesKey("leveling_start_epoch_day")
        val LEVELING_LAST_COMPLETED_EPOCH_DAY = androidx.datastore.preferences.core.longPreferencesKey("leveling_last_completed_epoch_day")
        val TODAY_LOGGED_LEVEL_MINUTES = intPreferencesKey("today_logged_level_minutes")
        val TODAY_LOGGED_EPOCH_DAY = androidx.datastore.preferences.core.longPreferencesKey("today_logged_epoch_day")
        val CURRENT_STREAK = intPreferencesKey("current_streak")
        val EMERGENCY_PAUSE_MINUTES = intPreferencesKey("emergency_pause_minutes")
        val VISIBLE_ON_LEADERBOARD = booleanPreferencesKey("visible_on_leaderboard")
    }

    val preferencesFlow: Flow<UserPreferences> = context.studySyncDataStore.data.map { prefs ->
        val major = prefs[Keys.MAJOR_YEAR] ?: "General Studies"
        val day1 = (prefs[Keys.LEVELING_DAY1_MINUTES] ?: 25).coerceIn(5, 180)
        val cap = (prefs[Keys.LEVELING_CAP_MINUTES] ?: 180).coerceIn(day1, 360)
        UserPreferences(
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Student",
            majorAndYear = major,
            sidebarSubtitle = major,
            dailyStudyTargetHours = prefs[Keys.DAILY_TARGET] ?: 4.0f,
            blockerMasterEnabled = prefs[Keys.BLOCKER_ENABLED] ?: true,
            blockerStrictness = prefs[Keys.BLOCKER_STRICTNESS] ?: "strict",
            focusMinutes = (prefs[Keys.FOCUS_MINUTES] ?: day1).coerceIn(5, 360),
            shortBreakMinutes = prefs[Keys.SHORT_BREAK_MINUTES] ?: 5,
            longBreakMinutes = prefs[Keys.LONG_BREAK_MINUTES] ?: 15,
            longBreakAfter = prefs[Keys.LONG_BREAK_AFTER] ?: 4,
            autoStartBreaks = prefs[Keys.AUTO_START_BREAKS] ?: true,
            distractionFreeOnStart = prefs[Keys.DISTRACTION_FREE_START] ?: true,
            deadlineAlerts = prefs[Keys.DEADLINE_ALERTS] ?: true,
            studyBlockReminders = prefs[Keys.BLOCK_REMINDERS] ?: true,
            dailyRecap = prefs[Keys.DAILY_RECAP] ?: false,
            focusSessionsCompleted = (prefs[Keys.FOCUS_SESSIONS_COMPLETED] ?: 0).coerceAtLeast(0),
            totalFocusMinutes = (prefs[Keys.TOTAL_FOCUS_MINUTES] ?: 0).coerceAtLeast(0),
            breakIntervalMinutes = (prefs[Keys.BREAK_INTERVAL_MINUTES] ?: 30).let { if (it == 60) 60 else 30 },
            mandatoryBreakMinutes = (prefs[Keys.MANDATORY_BREAK_MINUTES] ?: 5).let { if (it == 10) 10 else 5 },
            enforceAutoBreaks = prefs[Keys.ENFORCE_AUTO_BREAKS] ?: true,
            level = (prefs[Keys.LEVEL] ?: 1).coerceIn(1, 500),
            xp = (prefs[Keys.XP] ?: 0).coerceAtLeast(0),
            adaptiveLevelingEnabled = prefs[Keys.ADAPTIVE_LEVELING] ?: true,
            levelingDay1Minutes = day1,
            levelIncrementMinutes = (prefs[Keys.LEVEL_INCREMENT_MINUTES] ?: 5).coerceIn(1, 30),
            levelingCapMinutes = cap,
            levelingStartEpochDay = prefs[Keys.LEVELING_START_EPOCH_DAY] ?: 0L,
            levelingLastCompletedEpochDay = prefs[Keys.LEVELING_LAST_COMPLETED_EPOCH_DAY] ?: 0L,
            todayLoggedLevelMinutes = (prefs[Keys.TODAY_LOGGED_LEVEL_MINUTES] ?: 0).coerceAtLeast(0),
            todayLoggedEpochDay = prefs[Keys.TODAY_LOGGED_EPOCH_DAY] ?: 0L,
            currentStreak = (prefs[Keys.CURRENT_STREAK] ?: 0).coerceAtLeast(0),
            emergencyPauseDurationMinutes = (prefs[Keys.EMERGENCY_PAUSE_MINUTES] ?: 5).coerceIn(1, 15),
            visibleOnLeaderboard = prefs[Keys.VISIBLE_ON_LEADERBOARD] ?: true
        )
    }

    suspend fun savePreferences(updated: UserPreferences) {
        context.studySyncDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = updated.displayName
            prefs[Keys.MAJOR_YEAR] = updated.majorAndYear
            prefs[Keys.DAILY_TARGET] = updated.dailyStudyTargetHours
            prefs[Keys.BLOCKER_ENABLED] = updated.blockerMasterEnabled
            prefs[Keys.BLOCKER_STRICTNESS] = updated.blockerStrictness
            prefs[Keys.FOCUS_MINUTES] = updated.focusMinutes.coerceIn(5, 360)
            prefs[Keys.SHORT_BREAK_MINUTES] = updated.shortBreakMinutes.coerceIn(1, 30)
            prefs[Keys.LONG_BREAK_MINUTES] = updated.longBreakMinutes.coerceIn(5, 60)
            prefs[Keys.LONG_BREAK_AFTER] = updated.longBreakAfter.coerceIn(2, 8)
            prefs[Keys.AUTO_START_BREAKS] = updated.autoStartBreaks
            prefs[Keys.DISTRACTION_FREE_START] = updated.distractionFreeOnStart
            prefs[Keys.DEADLINE_ALERTS] = updated.deadlineAlerts
            prefs[Keys.BLOCK_REMINDERS] = updated.studyBlockReminders
            prefs[Keys.DAILY_RECAP] = updated.dailyRecap
            prefs[Keys.BREAK_INTERVAL_MINUTES] = if (updated.breakIntervalMinutes == 60) 60 else 30
            prefs[Keys.MANDATORY_BREAK_MINUTES] = if (updated.mandatoryBreakMinutes == 10) 10 else 5
            prefs[Keys.ENFORCE_AUTO_BREAKS] = updated.enforceAutoBreaks
            prefs[Keys.ADAPTIVE_LEVELING] = updated.adaptiveLevelingEnabled
            prefs[Keys.LEVEL_INCREMENT_MINUTES] = updated.levelIncrementMinutes.coerceIn(1, 30)
            prefs[Keys.EMERGENCY_PAUSE_MINUTES] = updated.emergencyPauseDurationMinutes.coerceIn(1, 15)
            prefs[Keys.VISIBLE_ON_LEADERBOARD] = updated.visibleOnLeaderboard
        }
    }

    suspend fun configureDailyLevelingPlan(
        day1Minutes: Int,
        dailyIncrementMinutes: Int,
        maxCapMinutes: Int,
        todayEpochDay: Long,
        resetToDayOne: Boolean
    ) {
        val safeDay1 = day1Minutes.coerceIn(5, 180)
        val safeIncrement = dailyIncrementMinutes.coerceIn(1, 30)
        val safeCap = maxCapMinutes.coerceIn(safeDay1, 360)
        context.studySyncDataStore.edit { prefs ->
            prefs[Keys.LEVELING_DAY1_MINUTES] = safeDay1
            prefs[Keys.LEVEL_INCREMENT_MINUTES] = safeIncrement
            prefs[Keys.LEVELING_CAP_MINUTES] = safeCap
            prefs[Keys.ADAPTIVE_LEVELING] = true

            val effectiveLevel = if (resetToDayOne) {
                prefs[Keys.LEVELING_START_EPOCH_DAY] = todayEpochDay
                prefs[Keys.LEVELING_LAST_COMPLETED_EPOCH_DAY] = 0L
                prefs[Keys.TODAY_LOGGED_LEVEL_MINUTES] = 0
                prefs[Keys.TODAY_LOGGED_EPOCH_DAY] = todayEpochDay
                prefs[Keys.LEVEL] = 1
                1
            } else {
                val existingStart = prefs[Keys.LEVELING_START_EPOCH_DAY] ?: 0L
                if (existingStart == 0L) {
                    prefs[Keys.LEVELING_START_EPOCH_DAY] = todayEpochDay
                }
                (prefs[Keys.LEVEL] ?: 1).coerceIn(1, 500)
            }
            val todayTarget = (safeDay1 + (effectiveLevel - 1) * safeIncrement).coerceIn(5, safeCap)
            prefs[Keys.FOCUS_MINUTES] = todayTarget
        }
    }

    suspend fun syncDailyLevelRollover(todayEpochDay: Long) {
        context.studySyncDataStore.edit { prefs ->
            val startDay = prefs[Keys.LEVELING_START_EPOCH_DAY] ?: 0L
            val day1 = (prefs[Keys.LEVELING_DAY1_MINUTES] ?: 25).coerceIn(5, 180)
            val increment = (prefs[Keys.LEVEL_INCREMENT_MINUTES] ?: 5).coerceIn(1, 30)
            val cap = (prefs[Keys.LEVELING_CAP_MINUTES] ?: 180).coerceIn(day1, 360)
            val adaptiveOn = prefs[Keys.ADAPTIVE_LEVELING] ?: true

            if (startDay == 0L) {
                prefs[Keys.LEVELING_START_EPOCH_DAY] = todayEpochDay
            } else if (adaptiveOn && todayEpochDay > startDay) {
                val calendarDayLevel = ((todayEpochDay - startDay).toInt() + 1).coerceIn(1, 500)
                val currentLevel = (prefs[Keys.LEVEL] ?: 1).coerceIn(1, 500)
                if (calendarDayLevel > currentLevel) {
                    prefs[Keys.LEVEL] = calendarDayLevel
                    val targetToday = (day1 + (calendarDayLevel - 1) * increment).coerceIn(5, cap)
                    prefs[Keys.FOCUS_MINUTES] = targetToday
                }
            }

            val loggedDay = prefs[Keys.TODAY_LOGGED_EPOCH_DAY] ?: 0L
            if (loggedDay != todayEpochDay) {
                prefs[Keys.TODAY_LOGGED_LEVEL_MINUTES] = 0
                prefs[Keys.TODAY_LOGGED_EPOCH_DAY] = todayEpochDay
            }
        }
    }

    suspend fun completeCurrentDayLevel(todayEpochDay: Long): SessionCompletionResult {
        var result = SessionCompletionResult(1, false, 0, 0, 25, 0, 0, 0)
        context.studySyncDataStore.edit { prefs ->
            val day1 = (prefs[Keys.LEVELING_DAY1_MINUTES] ?: 25).coerceIn(5, 180)
            val increment = (prefs[Keys.LEVEL_INCREMENT_MINUTES] ?: 5).coerceIn(1, 30)
            val cap = (prefs[Keys.LEVELING_CAP_MINUTES] ?: 180).coerceIn(day1, 360)
            val currentLevel = (prefs[Keys.LEVEL] ?: 1).coerceIn(1, 500)
            val todayTarget = (day1 + (currentLevel - 1) * increment).coerceIn(5, cap)
            val loggedDay = prefs[Keys.TODAY_LOGGED_EPOCH_DAY] ?: 0L
            val prevLoggedToday = if (loggedDay == todayEpochDay) (prefs[Keys.TODAY_LOGGED_LEVEL_MINUTES] ?: 0) else 0
            val addedMinutes = (todayTarget - prevLoggedToday).coerceAtLeast(0)

            val currentCount = prefs[Keys.FOCUS_SESSIONS_COMPLETED] ?: 0
            val currentMins = prefs[Keys.TOTAL_FOCUS_MINUTES] ?: 0
            val currentXp = (prefs[Keys.XP] ?: 0).coerceAtLeast(0)
            val currentStreak = (prefs[Keys.CURRENT_STREAK] ?: 0) + 1

            val xpEarned = (todayTarget * 10) + 50
            val newXp = currentXp + xpEarned
            val newLevel = (currentLevel + 1).coerceAtMost(500)
            val nextTarget = (day1 + (newLevel - 1) * increment).coerceIn(5, cap)

            if ((prefs[Keys.LEVELING_START_EPOCH_DAY] ?: 0L) == 0L) {
                prefs[Keys.LEVELING_START_EPOCH_DAY] = todayEpochDay
            }
            prefs[Keys.LEVELING_LAST_COMPLETED_EPOCH_DAY] = todayEpochDay
            prefs[Keys.TODAY_LOGGED_EPOCH_DAY] = todayEpochDay
            prefs[Keys.TODAY_LOGGED_LEVEL_MINUTES] = todayTarget
            prefs[Keys.FOCUS_SESSIONS_COMPLETED] = currentCount + 1
            prefs[Keys.TOTAL_FOCUS_MINUTES] = currentMins + addedMinutes.coerceAtLeast(todayTarget)
            prefs[Keys.LEVEL] = newLevel
            prefs[Keys.XP] = newXp
            prefs[Keys.CURRENT_STREAK] = currentStreak
            prefs[Keys.FOCUS_MINUTES] = nextTarget

            result = SessionCompletionResult(
                newLevel = newLevel,
                leveledUp = newLevel > currentLevel,
                xpEarned = xpEarned,
                newXp = newXp,
                nextFocusMinutes = nextTarget,
                totalFocusMinutes = currentMins + addedMinutes.coerceAtLeast(todayTarget),
                sessionsCompleted = currentCount + 1,
                currentStreak = currentStreak
            )
        }
        return result
    }

    suspend fun updateBreakCadence(
        intervalMinutes: Int,
        breakMinutes: Int,
        enforceAutoBreaks: Boolean
    ) {
        context.studySyncDataStore.edit { prefs ->
            prefs[Keys.BREAK_INTERVAL_MINUTES] = if (intervalMinutes == 60) 60 else 30
            prefs[Keys.MANDATORY_BREAK_MINUTES] = if (breakMinutes == 10) 10 else 5
            prefs[Keys.SHORT_BREAK_MINUTES] = if (breakMinutes == 10) 10 else 5
            prefs[Keys.ENFORCE_AUTO_BREAKS] = enforceAutoBreaks
        }
    }

    suspend fun updateAdaptiveLeveling(enabled: Boolean, incrementMinutes: Int = 5) {
        context.studySyncDataStore.edit { prefs ->
            prefs[Keys.ADAPTIVE_LEVELING] = enabled
            prefs[Keys.LEVEL_INCREMENT_MINUTES] = incrementMinutes.coerceIn(1, 30)
        }
    }

    suspend fun updateDisplayNameIfDefault(googleDisplayName: String) {
        if (googleDisplayName.isBlank()) return
        context.studySyncDataStore.edit { prefs ->
            val current = prefs[Keys.DISPLAY_NAME]
            if (current.isNullOrBlank() || current == "Student" || current == "Maya Lin") {
                prefs[Keys.DISPLAY_NAME] = googleDisplayName.trim().take(50)
            }
        }
    }

    suspend fun recordFocusSessionCompleted(
        durationMinutes: Int,
        todayEpochDay: Long
    ): SessionCompletionResult {
        var result = SessionCompletionResult(1, false, 0, 0, 25, 0, 0, 0)
        context.studySyncDataStore.edit { prefs ->
            val currentCount = prefs[Keys.FOCUS_SESSIONS_COMPLETED] ?: 0
            val currentMins = prefs[Keys.TOTAL_FOCUS_MINUTES] ?: 0
            val currentLevel = (prefs[Keys.LEVEL] ?: 1).coerceIn(1, 500)
            val currentXp = (prefs[Keys.XP] ?: 0).coerceAtLeast(0)
            val day1 = (prefs[Keys.LEVELING_DAY1_MINUTES] ?: 25).coerceIn(5, 180)
            val cap = (prefs[Keys.LEVELING_CAP_MINUTES] ?: 180).coerceIn(day1, 360)
            val currentFocus = prefs[Keys.FOCUS_MINUTES] ?: day1
            val adaptiveOn = prefs[Keys.ADAPTIVE_LEVELING] ?: true
            val increment = (prefs[Keys.LEVEL_INCREMENT_MINUTES] ?: 5).coerceIn(1, 30)
            val currentStreak = (prefs[Keys.CURRENT_STREAK] ?: 0) + 1

            val loggedDay = prefs[Keys.TODAY_LOGGED_EPOCH_DAY] ?: 0L
            val prevLoggedToday = if (loggedDay == todayEpochDay) (prefs[Keys.TODAY_LOGGED_LEVEL_MINUTES] ?: 0) else 0
            val newLoggedToday = prevLoggedToday + durationMinutes.coerceAtLeast(1)

            val xpEarned = (durationMinutes.coerceAtLeast(1) * 10) + 50
            val newXp = currentXp + xpEarned
            val newLevel = (currentLevel + 1).coerceAtMost(500)
            val nextFocusMinutes = if (adaptiveOn) {
                (day1 + (newLevel - 1) * increment).coerceIn(5, cap)
            } else {
                currentFocus
            }

            if ((prefs[Keys.LEVELING_START_EPOCH_DAY] ?: 0L) == 0L) {
                prefs[Keys.LEVELING_START_EPOCH_DAY] = todayEpochDay
            }
            prefs[Keys.TODAY_LOGGED_EPOCH_DAY] = todayEpochDay
            prefs[Keys.TODAY_LOGGED_LEVEL_MINUTES] = newLoggedToday
            prefs[Keys.LEVELING_LAST_COMPLETED_EPOCH_DAY] = todayEpochDay
            prefs[Keys.FOCUS_SESSIONS_COMPLETED] = currentCount + 1
            prefs[Keys.TOTAL_FOCUS_MINUTES] = currentMins + durationMinutes
            prefs[Keys.LEVEL] = newLevel
            prefs[Keys.XP] = newXp
            prefs[Keys.CURRENT_STREAK] = currentStreak
            if (adaptiveOn) {
                prefs[Keys.FOCUS_MINUTES] = nextFocusMinutes
            }

            result = SessionCompletionResult(
                newLevel = newLevel,
                leveledUp = newLevel > currentLevel,
                xpEarned = xpEarned,
                newXp = newXp,
                nextFocusMinutes = nextFocusMinutes,
                totalFocusMinutes = currentMins + durationMinutes,
                sessionsCompleted = currentCount + 1,
                currentStreak = currentStreak
            )
        }
        return result
    }

    suspend fun updateFocusDurations(focus: Int, shortBreak: Int, longBreak: Int) {
        context.studySyncDataStore.edit { prefs ->
            prefs[Keys.FOCUS_MINUTES] = focus.coerceIn(5, 360)
            prefs[Keys.SHORT_BREAK_MINUTES] = shortBreak.coerceIn(1, 30)
            prefs[Keys.LONG_BREAK_MINUTES] = longBreak.coerceIn(5, 60)
        }
    }

    suspend fun resetToDefaults() {
        context.studySyncDataStore.edit { it.clear() }
    }
}
