package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.graphics.vector.ImageVector

object Routes {
    const val DASHBOARD = "dashboard"
    const val STUDY_PLANNER = "study_planner"
    const val MY_TASKS = "my_tasks"
    const val FOCUS_MODE = "focus_mode"
    const val LEVELING = "leveling"
    const val FRIENDS = "friends"
    const val ASSIGNMENTS = "assignments"
    const val ANALYTICS = "analytics"
    const val SMART_GOALS = "smart_goals"
    const val SETTINGS = "settings"
}

data class NavDestinationItem(
    val route: String,
    val label: String,
    val shortLabel: String,
    val icon: ImageVector
)

val AllNavDestinations = listOf(
    NavDestinationItem(Routes.DASHBOARD, "Dashboard", "Dashboard", Icons.Outlined.Dashboard),
    NavDestinationItem(Routes.STUDY_PLANNER, "Study Planner", "Planner", Icons.Outlined.CalendarMonth),
    NavDestinationItem(Routes.MY_TASKS, "My Tasks", "Tasks", Icons.Outlined.CheckBox),
    NavDestinationItem(Routes.FOCUS_MODE, "Focus Mode", "Focus", Icons.Outlined.Timer),
    NavDestinationItem(Routes.LEVELING, "Study Levels", "Levels", Icons.Outlined.AutoGraph),
    NavDestinationItem(Routes.FRIENDS, "Friends & Ranks", "Friends", Icons.Outlined.EmojiEvents),
    NavDestinationItem(Routes.ASSIGNMENTS, "Assignments", "Assign", Icons.Outlined.Assignment),
    NavDestinationItem(Routes.ANALYTICS, "Analytics", "Analytics", Icons.Outlined.BarChart),
    NavDestinationItem(Routes.SMART_GOALS, "SMART Goals", "Goals", Icons.Outlined.Flag),
    NavDestinationItem(Routes.SETTINGS, "Settings", "Settings", Icons.Outlined.Settings)
)
