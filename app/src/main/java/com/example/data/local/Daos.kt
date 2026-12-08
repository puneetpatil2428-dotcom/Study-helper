package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyBlockDao {
    @Query("SELECT * FROM study_blocks ORDER BY startTime ASC")
    fun getAll(): Flow<List<StudyBlockEntity>>

    @Query("SELECT COUNT(*) FROM study_blocks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StudyBlockEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: StudyBlockEntity)

    @Update
    suspend fun update(item: StudyBlockEntity)

    @Query("DELETE FROM study_blocks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM study_blocks")
    suspend fun deleteAll()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks")
    fun getAll(): Flow<List<TaskEntity>>

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TaskEntity)

    @Update
    suspend fun update(item: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

@Dao
interface AssignmentDao {
    @Query("SELECT * FROM assignments")
    fun getAll(): Flow<List<AssignmentEntity>>

    @Query("SELECT COUNT(*) FROM assignments")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AssignmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AssignmentEntity)

    @Update
    suspend fun update(item: AssignmentEntity)

    @Query("DELETE FROM assignments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM assignments")
    suspend fun deleteAll()
}

@Dao
interface SmartGoalDao {
    @Query("SELECT * FROM smart_goals")
    fun getAll(): Flow<List<SmartGoalEntity>>

    @Query("SELECT COUNT(*) FROM smart_goals")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SmartGoalEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SmartGoalEntity)

    @Update
    suspend fun update(item: SmartGoalEntity)

    @Query("DELETE FROM smart_goals WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM smart_goals")
    suspend fun deleteAll()
}

@Dao
interface BlockedAppDao {
    @Query("SELECT * FROM blocked_apps")
    fun getAll(): Flow<List<BlockedAppEntity>>

    @Query("SELECT COUNT(*) FROM blocked_apps")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<BlockedAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BlockedAppEntity)

    @Update
    suspend fun update(item: BlockedAppEntity)

    @Query("DELETE FROM blocked_apps WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM blocked_apps")
    suspend fun deleteAll()
}
