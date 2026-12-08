package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_blocks")
data class StudyBlockEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val day: String,
    val startTime: String,
    val endTime: String,
    val category: String,
    val completed: Boolean = false
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val subject: String,
    val category: String,
    val priority: String,
    val due: String,
    val completed: Boolean = false,
    val showOnDashboard: Boolean = true
)

@Entity(tableName = "assignments")
data class AssignmentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val course: String,
    val weight: String,
    val due: String,
    val status: String
)

@Entity(tableName = "smart_goals")
data class SmartGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val why: String,
    val currentProgress: Int,
    val targetUnits: Int,
    val targetDate: String,
    val subject: String
)

@Entity(tableName = "blocked_apps")
data class BlockedAppEntity(
    @PrimaryKey val id: String,
    val name: String,
    val domain: String,
    val category: String,
    val blocked: Boolean = true,
    val packageName: String = ""
)
