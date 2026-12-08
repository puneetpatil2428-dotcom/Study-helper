package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.ui.StudySyncUtils
import com.example.ui.navigation.AllNavDestinations
import com.example.ui.navigation.Routes
import com.example.ui.theme.StudySyncTheme
import kotlinx.coroutines.launch

@Composable
fun StudySyncShell(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    pendingTasksCount: Int,
    displayName: String,
    sidebarSubtitle: String,
    urgentTasks: List<TaskEntity>,
    focusSessionsCompleted: Int,
    longBreakAfter: Int,
    searchQuery: String? = null,
    searchPlaceholder: String = "Search tasks or schedule...",
    onSearchQueryChange: ((String) -> Unit)? = null,
    hideNavigationChrome: Boolean = false,
    topBarExtraAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = StudySyncTheme.colors
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showNotifications by remember { mutableStateOf(false) }

    if (showNotifications) {
        NotificationsDialog(
            urgentTasks = urgentTasks,
            focusSessionsCompleted = focusSessionsCompleted,
            longBreakAfter = longBreakAfter,
            onDismiss = { showNotifications = false }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val isExpanded = maxWidth >= 840.dp

        BackHandler(enabled = drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (!hideNavigationChrome) {
                    StudySyncSidebarContent(
                        currentRoute = currentRoute,
                        pendingTasksCount = pendingTasksCount,
                        displayName = displayName,
                        sidebarSubtitle = sidebarSubtitle,
                        showCloseButton = false,
                        onClose = {},
                        onNavigate = onNavigate,
                        modifier = Modifier
                            .width(250.dp)
                            .fillMaxHeight()
                    )
                }
                MainWorkspaceColumn(
                    isExpanded = true,
                    currentRoute = currentRoute,
                    displayName = displayName,
                    pendingTasksCount = pendingTasksCount,
                    searchQuery = searchQuery,
                    searchPlaceholder = searchPlaceholder,
                    onSearchQueryChange = onSearchQueryChange,
                    hideBottomBar = true,
                    onOpenDrawer = {},
                    onOpenNotifications = { showNotifications = true },
                    onNavigate = onNavigate,
                    topBarExtraAction = topBarExtraAction,
                    content = content
                )
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = !hideNavigationChrome,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = colors.sidebar,
                        drawerContentColor = colors.onSidebar,
                        modifier = Modifier.width(272.dp)
                    ) {
                        StudySyncSidebarContent(
                            currentRoute = currentRoute,
                            pendingTasksCount = pendingTasksCount,
                            displayName = displayName,
                            sidebarSubtitle = sidebarSubtitle,
                            showCloseButton = true,
                            onClose = { scope.launch { drawerState.close() } },
                            onNavigate = { route ->
                                scope.launch { drawerState.close() }
                                onNavigate(route)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            ) {
                MainWorkspaceColumn(
                    isExpanded = false,
                    currentRoute = currentRoute,
                    displayName = displayName,
                    pendingTasksCount = pendingTasksCount,
                    searchQuery = searchQuery,
                    searchPlaceholder = searchPlaceholder,
                    onSearchQueryChange = onSearchQueryChange,
                    hideBottomBar = hideNavigationChrome,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onOpenNotifications = { showNotifications = true },
                    onNavigate = onNavigate,
                    topBarExtraAction = topBarExtraAction,
                    content = content
                )
            }
        }
    }
}

@Composable
private fun MainWorkspaceColumn(
    isExpanded: Boolean,
    currentRoute: String,
    displayName: String,
    pendingTasksCount: Int,
    searchQuery: String?,
    searchPlaceholder: String,
    onSearchQueryChange: ((String) -> Unit)?,
    hideBottomBar: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenNotifications: () -> Unit,
    onNavigate: (String) -> Unit,
    topBarExtraAction: (@Composable () -> Unit)?,
    content: @Composable () -> Unit
) {
    val colors = StudySyncTheme.colors
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            StudySyncTopBar(
                isExpanded = isExpanded,
                displayName = displayName,
                searchQuery = searchQuery,
                searchPlaceholder = searchPlaceholder,
                onSearchQueryChange = onSearchQueryChange,
                onOpenDrawer = onOpenDrawer,
                onOpenNotifications = onOpenNotifications,
                onOpenSettings = { onNavigate(Routes.SETTINGS) },
                extraAction = topBarExtraAction
            )
        },
        bottomBar = {
            if (!hideBottomBar) {
                StudySyncMobileBottomBar(
                    currentRoute = currentRoute,
                    pendingTasksCount = pendingTasksCount,
                    onNavigate = onNavigate,
                    onOpenMore = onOpenDrawer
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            content()
        }
    }
}

@Composable
private fun StudySyncTopBar(
    isExpanded: Boolean,
    displayName: String,
    searchQuery: String?,
    searchPlaceholder: String,
    onSearchQueryChange: ((String) -> Unit)?,
    onOpenDrawer: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    extraAction: (@Composable () -> Unit)?
) {
    val colors = StudySyncTheme.colors
    val todayLabel = remember { StudySyncUtils.formattedTodayDate() }
    val initials = remember(displayName) { StudySyncUtils.initialsFor(displayName) }

    Surface(
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isExpanded) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("open_sidebar_button")
                            .clickable(onClick = onOpenDrawer)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = "Open navigation menu",
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (isExpanded || onSearchQueryChange == null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = if (onSearchQueryChange == null) Modifier.weight(1f) else Modifier
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = colors.onSurfaceMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = todayLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onSearchQueryChange != null && searchQuery != null) {
                    if (isExpanded) Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .then(if (isExpanded) Modifier.widthIn(min = 220.dp, max = 300.dp) else Modifier.weight(1f))
                            .height(42.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = colors.onSurfaceMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = searchPlaceholder,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("topbar_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = colors.onSurfaceMuted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onSearchQueryChange("") }
                                )
                            }
                        }
                    }
                }

                if (extraAction != null) {
                    extraAction()
                }

                // Notification bell with red dot badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("notifications_button")
                        .clickable(onClick = onOpenNotifications)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = colors.onSurfaceMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-8).dp, y = 8.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.danger)
                        )
                    }
                }

                // Profile avatar circle
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("profile_avatar_button")
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            HorizontalDivider(color = colors.outline)
        }
    }
}

@Composable
private fun StudySyncSidebarContent(
    currentRoute: String,
    pendingTasksCount: Int,
    displayName: String,
    sidebarSubtitle: String,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudySyncTheme.colors
    val initials = remember(displayName) { StudySyncUtils.initialsFor(displayName) }

    Column(
        modifier = modifier
            .background(colors.sidebar)
            .statusBarsPadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Brand Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.clickable { onNavigate(Routes.DASHBOARD) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(colors.primaryAccent, colors.secondaryAccent)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "StudySync",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSidebar
                        )
                        Text(
                            text = "Plan. Focus. Achieve.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSidebarMuted
                        )
                    }
                }
                if (showCloseButton) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close navigation menu",
                            tint = colors.onSidebarMuted
                        )
                    }
                }
            }

            // Navigation Links
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AllNavDestinations.forEach { item ->
                    val isActive = currentRoute == item.route
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isActive) colors.sidebarActive else colors.sidebar)
                            .testTag("nav_item_${item.route}")
                            .clickable { onNavigate(item.route) }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = if (isActive) colors.primaryAccent else colors.onSidebarMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isActive) colors.onSidebar else colors.onSidebarMuted
                            )
                        }
                        if (item.route == Routes.MY_TASKS && pendingTasksCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = pendingTasksCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Profile Footer
        Column {
            HorizontalDivider(color = colors.sidebarHover)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onNavigate(Routes.SETTINGS) }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSidebar,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sidebarSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSidebarMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Account settings",
                    tint = colors.onSidebarMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StudySyncMobileBottomBar(
    currentRoute: String,
    pendingTasksCount: Int,
    onNavigate: (String) -> Unit,
    onOpenMore: () -> Unit
) {
    val colors = StudySyncTheme.colors
    val primaryNavItems = AllNavDestinations.take(4)
    val isMoreActive = currentRoute !in primaryNavItems.map { it.route }

    Surface(
        color = colors.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = colors.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                primaryNavItems.forEach { item ->
                    val active = currentRoute == item.route
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .testTag("bottom_nav_${item.route}")
                            .clickable { onNavigate(item.route) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.shortLabel,
                                tint = if (active) MaterialTheme.colorScheme.primary else colors.onSurfaceMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            if (item.route == Routes.MY_TASKS && pendingTasksCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 6.dp, y = (-3).dp)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pendingTasksCount.coerceAtMost(9).toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                        Text(
                            text = item.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.primary else colors.onSurfaceMuted,
                            maxLines = 1
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .testTag("bottom_nav_more")
                        .clickable(onClick = onOpenMore)
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Menu,
                        contentDescription = "More",
                        tint = if (isMoreActive) MaterialTheme.colorScheme.primary else colors.onSurfaceMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMoreActive) MaterialTheme.colorScheme.primary else colors.onSurfaceMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
