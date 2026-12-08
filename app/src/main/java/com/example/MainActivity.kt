package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.blocker.FocusBlockerPrefs
import com.example.data.firebase.GoogleAuthHelper
import com.example.data.firebase.GoogleAuthOutcome
import com.example.notifications.StudySyncNotificationHelper
import com.example.ui.SocialViewModel
import com.example.ui.StudySyncUtils
import com.example.ui.StudySyncViewModel
import com.example.ui.components.StudySyncShell
import com.example.ui.navigation.Routes
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AssignmentsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FocusModeScreen
import com.example.ui.screens.FriendsLeaderboardScreen
import com.example.ui.screens.LevelingScreen
import com.example.ui.screens.MyTasksScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartGoalsScreen
import com.example.ui.screens.StudyPlannerScreen
import com.example.ui.theme.StudySyncTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val studySyncViewModel: StudySyncViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleBlockerShieldIntent(intent)
        setContent {
            StudySyncTheme {
                StudySyncRoot(
                    activity = this,
                    studySyncViewModel = studySyncViewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        studySyncViewModel.refreshAccessibilityStatus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleBlockerShieldIntent(intent)
    }

    private fun handleBlockerShieldIntent(intent: Intent?) {
        val blockedApp = intent?.getStringExtra(FocusBlockerPrefs.EXTRA_BLOCKED_APP_NAME)
        if (!blockedApp.isNullOrBlank()) {
            studySyncViewModel.onBlockedAppIntercepted(blockedApp)
            intent.removeExtra(FocusBlockerPrefs.EXTRA_BLOCKED_APP_NAME)
            intent.removeExtra(FocusBlockerPrefs.EXTRA_BLOCKED_PACKAGE)
        }
    }
}

private fun observeFirebaseAuthUser(): Flow<FirebaseUser?> = callbackFlow {
    val firebaseAuth = runCatching { Firebase.auth }.getOrNull()
    if (firebaseAuth == null) {
        trySend(null)
        close()
        return@callbackFlow
    }
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    firebaseAuth.addAuthStateListener(listener)
    awaitClose { firebaseAuth.removeAuthStateListener(listener) }
}

@Composable
private fun StudySyncRoot(
    activity: ComponentActivity,
    studySyncViewModel: StudySyncViewModel
) {
    val authHelper = remember(activity) { GoogleAuthHelper(activity.applicationContext) }
    val authFlow = remember { observeFirebaseAuthUser() }
    val initialUser = remember { runCatching { Firebase.auth.currentUser }.getOrNull() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = initialUser)
    val scope = rememberCoroutineScope()

    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val triggerGoogleSignIn: () -> Unit = {
        scope.launch {
            isAuthLoading = true
            authError = null
            when (val outcome = authHelper.signInWithGoogle(activity)) {
                is GoogleAuthOutcome.Success -> {
                    authError = null
                }
                GoogleAuthOutcome.Cancelled -> {
                    authError = null
                }
                GoogleAuthOutcome.NoSavedCredentials -> {
                    authError = "No Google account available on this device. Please add a Google account in device settings and try again."
                }
                is GoogleAuthOutcome.Error -> {
                    authError = outcome.message
                }
            }
            isAuthLoading = false
        }
    }

    val triggerSignOut: () -> Unit = {
        scope.launch {
            isAuthLoading = true
            authError = null
            authHelper.signOut()
            isAuthLoading = false
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        studySyncViewModel.refreshAccessibilityStatus()
    }

    // Request POST_NOTIFICATIONS runtime permission on Android 13+ so heads-up pop-up alerts work out of the box
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !StudySyncNotificationHelper.hasNotificationPermission(activity)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            studySyncViewModel.refreshAccessibilityStatus()
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !StudySyncNotificationHelper.hasNotificationPermission(activity)
        ) {
            if (activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                // First-time prompt or permanently denied: try system launcher; users can also open system settings directly
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            StudySyncNotificationHelper.openNotificationSettings(activity)
        }
    }

    // Launch directly into StudySync — Google Sign-In is optional in Profile Settings
    // and compulsory only when using Friends & Leaderboard.
    StudySyncApp(
        signedInUser = currentUser,
        isAuthLoading = isAuthLoading,
        authError = authError,
        viewModel = studySyncViewModel,
        onSignInWithGoogle = triggerGoogleSignIn,
        onSignOut = triggerSignOut,
        onRequestNotificationPermission = requestNotificationPermission
    )
}

@Composable
fun StudySyncApp(
    signedInUser: FirebaseUser?,
    isAuthLoading: Boolean,
    authError: String?,
    viewModel: StudySyncViewModel,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.DASHBOARD

    // Only instantiate SocialViewModel and touch Firestore when a user is signed in.
    val appContext = LocalContext.current.applicationContext
    val socialViewModel: SocialViewModel? = if (signedInUser != null) {
        key(signedInUser.uid) {
            viewModel(
                key = signedInUser.uid,
                factory = viewModelFactory {
                    initializer { SocialViewModel(appContext, signedInUser) }
                }
            )
        }
    } else {
        null
    }

    if (signedInUser != null && socialViewModel != null) {
        LaunchedEffect(signedInUser.uid, signedInUser.displayName) {
            viewModel.syncGoogleDisplayName(signedInUser.displayName)
        }

        // Sync user's level, XP, focus minutes, and display name to Firestore leaderboard
        LaunchedEffect(
            signedInUser.uid,
            uiState.preferences.displayName,
            uiState.preferences.level,
            uiState.preferences.xp,
            uiState.preferences.totalFocusMinutes,
            uiState.preferences.focusSessionsCompleted,
            uiState.preferences.currentStreak,
            uiState.preferences.nextSessionTargetMinutes,
            uiState.preferences.visibleOnLeaderboard
        ) {
            if (!uiState.isLoading) {
                socialViewModel.syncUserStats(uiState.preferences)
            }
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        if (route != currentRoute) {
            navController.navigate(route) {
                popUpTo(Routes.DASHBOARD) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }

    // Real App Blocker Shield Dialog when FocusAppBlockerService intercepts a blocked app
    val interceptedApp = uiState.blockedAttemptAppName
    if (!interceptedApp.isNullOrBlank()) {
        val colors = StudySyncTheme.colors
        AlertDialog(
            onDismissRequest = viewModel::dismissBlockedAppDialog,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Block, contentDescription = null, tint = colors.dangerText)
                    Text("$interceptedApp Blocked")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "$interceptedApp is on your StudySync blocklist while your focus session is running.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Time remaining: ${StudySyncUtils.formatCountdown(uiState.timer.remainingSeconds)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissBlockedAppDialog()
                        navigateTo(Routes.FOCUS_MODE)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Back to Focus")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissBlockedAppDialog()
                        viewModel.triggerEmergencyPause("Needed access to $interceptedApp")
                        navigateTo(Routes.FOCUS_MODE)
                    }
                ) {
                    Text("Emergency Pause", color = colors.warningText)
                }
            }
        )
    }

    val searchPlaceholder = when (currentRoute) {
        Routes.DASHBOARD -> "Search tasks or schedule..."
        Routes.STUDY_PLANNER -> "Filter by subject or topic..."
        Routes.MY_TASKS -> "Search tasks or subjects..."
        else -> ""
    }
    val supportsSearch = currentRoute in setOf(
        Routes.DASHBOARD,
        Routes.STUDY_PLANNER,
        Routes.MY_TASKS
    )

    StudySyncShell(
        currentRoute = currentRoute,
        onNavigate = navigateTo,
        pendingTasksCount = uiState.pendingTasksCount,
        displayName = uiState.preferences.displayName,
        sidebarSubtitle = "Lv ${uiState.preferences.level} · ${uiState.preferences.xp} XP",
        urgentTasks = uiState.tasks,
        focusSessionsCompleted = uiState.preferences.focusSessionsCompleted,
        longBreakAfter = uiState.preferences.longBreakAfter.coerceAtLeast(2),
        searchQuery = if (supportsSearch) uiState.searchQuery else null,
        searchPlaceholder = searchPlaceholder,
        onSearchQueryChange = if (supportsSearch) viewModel::setSearchQuery else null,
        hideNavigationChrome = currentRoute == Routes.FOCUS_MODE && uiState.timer.distractionFree
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None }
        ) {
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    uiState = uiState,
                    onToggleScheduleBlock = viewModel::toggleStudyBlockCompletion,
                    onValidateSessionConflict = viewModel::validateStudySession,
                    onSaveStudyBlock = viewModel::saveStudyBlock,
                    onDeleteStudyBlock = viewModel::deleteStudyBlock,
                    onToggleTask = viewModel::toggleTaskCompletion,
                    onAddTask = { title, desc, cat, subj, prio, due ->
                        viewModel.addTask(title, desc, cat, subj, prio, due, showOnDashboard = true)
                    },
                    onDeleteTask = viewModel::deleteTask,
                    onToggleTimer = { viewModel.toggleTimerRunning(engageDistractionFreeIfConfigured = false) },
                    onResetTimer = viewModel::resetTimer,
                    onOpenFocusMode = { navigateTo(Routes.FOCUS_MODE) }
                )
            }

            composable(Routes.STUDY_PLANNER) {
                StudyPlannerScreen(
                    uiState = uiState,
                    onSelectDay = viewModel::selectPlannerDay,
                    onSetWeeklyView = viewModel::setWeeklyPlannerView,
                    onValidateConflict = viewModel::validateStudySession,
                    onSaveSession = viewModel::saveStudyBlock,
                    onDeleteSession = viewModel::deleteStudyBlock
                )
            }

            composable(Routes.MY_TASKS) {
                MyTasksScreen(
                    uiState = uiState,
                    onSelectCategory = viewModel::selectTaskCategory,
                    onSelectStatus = viewModel::selectTaskStatus,
                    onToggleTask = viewModel::toggleTaskCompletion,
                    onAddTask = { title, desc, cat, subj, prio, due ->
                        viewModel.addTask(title, desc, cat, subj, prio, due, showOnDashboard = true)
                    },
                    onDeleteTask = viewModel::deleteTask
                )
            }

            composable(Routes.FOCUS_MODE) {
                FocusModeScreen(
                    uiState = uiState,
                    onSwitchMode = viewModel::switchTimerMode,
                    onToggleRunning = { viewModel.toggleTimerRunning(engageDistractionFreeIfConfigured = true) },
                    onReset = viewModel::resetTimer,
                    onSkip = viewModel::skipTimerSession,
                    onStartBreakFromBanner = viewModel::startRecommendedBreak,
                    onToggleDistractionFree = viewModel::toggleDistractionFree,
                    onSelectSubject = viewModel::setFocusSubject,
                    onTaskLabelChange = viewModel::setFocusTaskLabel,
                    onAdjustFocusMinutes = viewModel::adjustFocusDurationMinutes,
                    onUpdateBreakCadence = viewModel::updateBreakCadence,
                    onUpdateAdaptiveLeveling = { enabled ->
                        viewModel.updateAdaptiveLeveling(enabled, uiState.preferences.levelIncrementMinutes)
                    },
                    onTriggerEmergencyPause = viewModel::triggerEmergencyPause,
                    onResumeFromEmergencyPause = viewModel::resumeFromEmergencyPause,
                    onResumeAfterMandatoryBreak = viewModel::resumeFocusAfterMandatoryBreak,
                    onSelectAudioTrack = viewModel::selectAudioTrack,
                    onToggleAudioPlayback = viewModel::toggleAudioPlayback,
                    onSetAudioVolume = viewModel::setAudioVolume,
                    onOpenLevelingSystem = { navigateTo(Routes.LEVELING) }
                )
            }

            composable(Routes.LEVELING) {
                LevelingScreen(
                    uiState = uiState,
                    onSyncPlanLive = viewModel::syncDailyLevelingPlanLive,
                    onSavePlan = viewModel::configureDailyLevelingPlan,
                    onStartLevelFocus = { targetMinutes ->
                        viewModel.prepareFocusForMinutes(targetMinutes)
                        navigateTo(Routes.FOCUS_MODE)
                    },
                    onCompleteTodayLevel = viewModel::completeTodayLevel,
                    onDismissBanner = viewModel::dismissLevelingBanner
                )
            }

            composable(Routes.FRIENDS) {
                // Compulsory Google Sign-In gate for Friends & Leaderboard
                if (signedInUser == null || socialViewModel == null) {
                    AuthScreen(
                        isLoading = isAuthLoading,
                        errorMessage = authError,
                        onGoogleSignInClick = onSignInWithGoogle
                    )
                } else {
                    val socialState by socialViewModel.uiState.collectAsStateWithLifecycle()
                    FriendsLeaderboardScreen(
                        socialState = socialState,
                        preferences = uiState.preferences,
                        onSelectTab = socialViewModel::selectTab,
                        onSendFriendRequest = socialViewModel::sendFriendRequest,
                        onAcceptRequest = { socialViewModel.respondToRequest(it, accept = true) },
                        onDeclineRequest = { socialViewModel.respondToRequest(it, accept = false) },
                        onRemoveFriend = socialViewModel::removeFriend,
                        onDismissMessages = socialViewModel::dismissMessages
                    )
                }
            }

            composable(Routes.ASSIGNMENTS) {
                AssignmentsScreen(
                    uiState = uiState,
                    onAddAssignment = viewModel::addAssignment,
                    onCycleStatus = viewModel::cycleAssignmentStatus,
                    onDeleteAssignment = viewModel::deleteAssignment
                )
            }

            composable(Routes.ANALYTICS) {
                AnalyticsScreen(
                    uiState = uiState,
                    onSelectTimeframe = viewModel::setAnalyticsTimeframe
                )
            }

            composable(Routes.SMART_GOALS) {
                SmartGoalsScreen(
                    uiState = uiState,
                    onAddGoal = viewModel::addSmartGoal,
                    onAdjustProgress = viewModel::adjustGoalProgress,
                    onDeleteGoal = viewModel::deleteGoal
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    uiState = uiState,
                    isSignedIn = signedInUser != null,
                    signedInEmail = signedInUser?.email,
                    signedInName = signedInUser?.displayName,
                    isAuthLoading = isAuthLoading,
                    authError = authError,
                    onSavePreferences = viewModel::savePreferences,
                    onToggleBlockedApp = viewModel::toggleBlockedApp,
                    onRemoveBlockedApp = viewModel::removeBlockedApp,
                    onAddBlockedApp = viewModel::addBlockedApp,
                    onResetData = viewModel::resetAllData,
                    onSignInWithGoogle = onSignInWithGoogle,
                    onSignOut = onSignOut,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onSendTestNotification = viewModel::sendTestPopupNotification,
                    onScheduleQuickReminder = viewModel::scheduleQuickStudyReminder
                )
            }
        }
    }
}
