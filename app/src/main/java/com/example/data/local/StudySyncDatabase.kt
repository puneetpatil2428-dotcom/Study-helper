package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StudyBlockEntity::class,
        TaskEntity::class,
        AssignmentEntity::class,
        SmartGoalEntity::class,
        BlockedAppEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class StudySyncDatabase : RoomDatabase() {
    abstract fun studyBlockDao(): StudyBlockDao
    abstract fun taskDao(): TaskDao
    abstract fun assignmentDao(): AssignmentDao
    abstract fun smartGoalDao(): SmartGoalDao
    abstract fun blockedAppDao(): BlockedAppDao

    companion object {
        @Volatile
        private var INSTANCE: StudySyncDatabase? = null

        fun getInstance(context: Context): StudySyncDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudySyncDatabase::class.java,
                    "studysync.db"
                )
                    .setJournalMode(JournalMode.TRUNCATE)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object DefaultSeedData {
    val studyBlocks = listOf(
        StudyBlockEntity("sp-1", "CS 301: Divide & Conquer Recurrences", "Master theorem practice problems", "Mon", "09:00", "10:30", "Computer Science", true),
        StudyBlockEntity("sch-1", "CS 301: Dynamic Programming Review", "Memoization vs bottom-up tabulation", "Tue", "08:30", "10:00", "Computer Science", true),
        StudyBlockEntity("sch-2", "MATH 240: Linear Algebra Problem Set", "Eigenvalues & Eigenvectors · Questions 1–8", "Tue", "10:30", "12:00", "Mathematics", true),
        StudyBlockEntity("sch-3", "BIO 115: Cell Signaling Lab Prep", "Review protocol and pre-lab notes", "Tue", "13:30", "15:00", "Biology", false),
        StudyBlockEntity("sch-4", "WRIT 202: Research Abstract Draft", "Outline 3 primary sources", "Tue", "16:00", "17:00", "Writing", false),
        StudyBlockEntity("sp-5", "WRIT 202: Literature Synthesis Draft", "Outline 3 primary sources", "Wed", "11:00", "12:30", "Writing", false),
        StudyBlockEntity("sp-6", "MATH 240: Orthogonal Projections", "Gram-Schmidt process exercises", "Thu", "14:00", "16:00", "Mathematics", false),
        StudyBlockEntity("sp-7", "CS 301: Graph Traversal Mock Quiz", "Timed BFS and DFS review", "Fri", "10:00", "11:30", "Computer Science", false)
    )

    val tasks = listOf(
        TaskEntity("t1", "Submit CS 301 Problem Set 4", "Complete dynamic programming proofs 1–4", "CS 301", "Assignment", "High", "Today, 5:00 PM", false, true),
        TaskEntity("t2", "Review Linear Algebra Midterm Topics", "Diagonalization and inner product spaces", "MATH 240", "Examination", "High", "Dec 11, 9:00 AM", false, false),
        TaskEntity("t3", "Annotate 3 journal articles for WRIT 202", "Highlight thesis and methodology sections", "WRIT 202", "Study", "Medium", "Today, 9:00 PM", false, true),
        TaskEntity("t4", "Review Eigenvalues flashcards", "Key spectral theorem proofs", "MATH 240", "Study", "Low", "Tomorrow, 10:00 AM", false, true),
        TaskEntity("t5", "Pick up lab goggles from bookstore", "Required before Thursday afternoon lab", "Personal", "Personal", "Low", "Dec 9, 3:00 PM", false, false),
        TaskEntity("t6", "Complete BIO 115 pre-lab quiz", "Online module on Canvas", "BIO 115", "Assignment", "High", "Today, 12:00 PM", true, true),
        TaskEntity("t7", "Organize week 14 lecture notes", "Sort PDFs and handwritten diagrams", "CS 301", "Study", "Low", "Today, 11:00 AM", true, true)
    )

    val assignments = listOf(
        AssignmentEntity("a1", "Dynamic Programming Problem Set 4", "CS 301", "12%", "Today, 5:00 PM", "In Progress"),
        AssignmentEntity("a2", "Research Synthesis Essay Draft", "WRIT 202", "20%", "Dec 10, 11:59 PM", "In Progress"),
        AssignmentEntity("a3", "Linear Algebra Problem Set 6", "MATH 240", "10%", "Dec 12, 5:00 PM", "Not Started"),
        AssignmentEntity("a4", "Cell Signaling Pre-Lab Worksheet", "BIO 115", "5%", "Today, 12:00 PM", "Submitted"),
        AssignmentEntity("a5", "Graph Theory Implementation Lab", "CS 301", "15%", "Dec 5, 11:59 PM", "Submitted")
    )

    val smartGoals = listOf(
        SmartGoalEntity("g1", "Complete 10 CS 301 Dynamic Programming Proofs", "Build mastery before the algorithms final exam", 7, 10, "Dec 15, 2026", "Computer Science"),
        SmartGoalEntity("g2", "Log 20 Pomodoro Focus Sessions This Week", "Eliminate phone distractions during evening study", 14, 20, "Dec 13, 2026", "Focus Habit"),
        SmartGoalEntity("g3", "Review All 8 Linear Algebra Problem Sets", "Achieve 90%+ on MATH 240 midterm", 5, 8, "Dec 11, 2026", "Mathematics"),
        SmartGoalEntity("g4", "Draft 1,800-Word Research Synthesis Paper", "Finish 48 hours ahead of WRIT 202 deadline", 1200, 1800, "Dec 10, 2026", "Writing")
    )

    val blockedApps = listOf(
        BlockedAppEntity("app-1", "Instagram", "instagram.com", "Social", true, "com.instagram.android"),
        BlockedAppEntity("app-2", "TikTok", "tiktok.com", "Video", true, "com.zhiliaoapp.musically"),
        BlockedAppEntity("app-3", "YouTube", "youtube.com", "Video", true, "com.google.android.youtube"),
        BlockedAppEntity("app-4", "Discord", "discord.com", "Messaging", true, "com.discord"),
        BlockedAppEntity("app-5", "Reddit", "reddit.com", "Social", true, "com.reddit.frontpage"),
        BlockedAppEntity("app-6", "X / Twitter", "x.com", "Social", false, "com.twitter.android"),
        BlockedAppEntity("app-7", "Netflix", "netflix.com", "Video", false, "com.netflix.mediaclient"),
        BlockedAppEntity("app-8", "Snapchat", "snapchat.com", "Social", false, "com.snapchat.android"),
        BlockedAppEntity("app-9", "Twitch", "twitch.tv", "Video", false, "tv.twitch.android.app")
    )
}
