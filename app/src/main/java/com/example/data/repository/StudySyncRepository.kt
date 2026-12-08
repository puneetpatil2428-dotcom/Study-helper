package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AssignmentEntity
import com.example.data.local.BlockedAppEntity
import com.example.data.local.DefaultSeedData
import com.example.data.local.SmartGoalEntity
import com.example.data.local.StudyBlockEntity
import com.example.data.local.StudySyncDatabase
import com.example.data.local.TaskEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow

class StudySyncRepository(
    private val database: StudySyncDatabase,
    private val preferencesRepository: UserPreferencesRepository
) {
    val studyBlocks: Flow<List<StudyBlockEntity>> = database.studyBlockDao().getAll()
    val tasks: Flow<List<TaskEntity>> = database.taskDao().getAll()
    val assignments: Flow<List<AssignmentEntity>> = database.assignmentDao().getAll()
    val smartGoals: Flow<List<SmartGoalEntity>> = database.smartGoalDao().getAll()
    val blockedApps: Flow<List<BlockedAppEntity>> = database.blockedAppDao().getAll()
    val preferences: Flow<UserPreferences> = preferencesRepository.preferencesFlow

    suspend fun ensureSeeded() {
        database.withTransaction {
            // Start with zero pre-added tasks, study blocks, assignments, or goals.
            // Only populate common distracting apps for the Focus Mode App Blocker list.
            if (database.blockedAppDao().count() == 0) {
                database.blockedAppDao().insertAll(DefaultSeedData.blockedApps)
            }
        }
    }

    suspend fun upsertStudyBlock(block: StudyBlockEntity) = database.studyBlockDao().upsert(block)
    suspend fun deleteStudyBlock(id: String) = database.studyBlockDao().deleteById(id)

    suspend fun upsertTask(task: TaskEntity) = database.taskDao().upsert(task)
    suspend fun deleteTask(id: String) = database.taskDao().deleteById(id)

    suspend fun upsertAssignment(assignment: AssignmentEntity) = database.assignmentDao().upsert(assignment)
    suspend fun deleteAssignment(id: String) = database.assignmentDao().deleteById(id)

    suspend fun upsertGoal(goal: SmartGoalEntity) = database.smartGoalDao().upsert(goal)
    suspend fun deleteGoal(id: String) = database.smartGoalDao().deleteById(id)

    suspend fun upsertBlockedApp(app: BlockedAppEntity) = database.blockedAppDao().upsert(app)
    suspend fun deleteBlockedApp(id: String) = database.blockedAppDao().deleteById(id)

    suspend fun savePreferences(prefs: UserPreferences) = preferencesRepository.savePreferences(prefs)
    suspend fun updateFocusDurations(focus: Int, shortBreak: Int, longBreak: Int) =
        preferencesRepository.updateFocusDurations(focus, shortBreak, longBreak)

    suspend fun updateBreakCadence(intervalMinutes: Int, breakMinutes: Int, enforceAutoBreaks: Boolean) =
        preferencesRepository.updateBreakCadence(intervalMinutes, breakMinutes, enforceAutoBreaks)

    suspend fun updateAdaptiveLeveling(enabled: Boolean, incrementMinutes: Int = 5) =
        preferencesRepository.updateAdaptiveLeveling(enabled, incrementMinutes)

    suspend fun configureDailyLevelingPlan(
        day1Minutes: Int,
        dailyIncrementMinutes: Int,
        maxCapMinutes: Int,
        todayEpochDay: Long,
        resetToDayOne: Boolean
    ) = preferencesRepository.configureDailyLevelingPlan(
        day1Minutes = day1Minutes,
        dailyIncrementMinutes = dailyIncrementMinutes,
        maxCapMinutes = maxCapMinutes,
        todayEpochDay = todayEpochDay,
        resetToDayOne = resetToDayOne
    )

    suspend fun syncDailyLevelRollover(todayEpochDay: Long) =
        preferencesRepository.syncDailyLevelRollover(todayEpochDay)

    suspend fun completeCurrentDayLevel(todayEpochDay: Long) =
        preferencesRepository.completeCurrentDayLevel(todayEpochDay)

    suspend fun updateDisplayNameIfDefault(googleDisplayName: String) =
        preferencesRepository.updateDisplayNameIfDefault(googleDisplayName)

    suspend fun recordFocusSessionCompleted(durationMinutes: Int, todayEpochDay: Long) =
        preferencesRepository.recordFocusSessionCompleted(durationMinutes, todayEpochDay)

    suspend fun resetAllData() {
        database.withTransaction {
            database.studyBlockDao().deleteAll()
            database.taskDao().deleteAll()
            database.assignmentDao().deleteAll()
            database.smartGoalDao().deleteAll()
            database.blockedAppDao().deleteAll()

            database.blockedAppDao().insertAll(DefaultSeedData.blockedApps)
        }
        preferencesRepository.resetToDefaults()
    }
}
