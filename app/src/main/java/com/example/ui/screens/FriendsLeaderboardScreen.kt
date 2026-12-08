package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.firebase.FriendshipDoc
import com.example.data.firebase.LeaderboardEntryDoc
import com.example.data.preferences.UserPreferences
import com.example.ui.SocialUiState
import com.example.ui.StudySyncUtils
import com.example.ui.components.GradientProgressBar
import com.example.ui.components.StudySyncCard
import com.example.ui.components.StudySyncPill
import com.example.ui.components.StudySyncPrimaryButton
import com.example.ui.theme.StudySyncTextTokens
import com.example.ui.theme.StudySyncTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FriendsLeaderboardScreen(
    socialState: SocialUiState,
    preferences: UserPreferences,
    onSelectTab: (Int) -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onDismissMessages: () -> Unit
) {
    val colors = StudySyncTheme.colors
    val clipboard = LocalClipboardManager.current
    var friendCodeInput by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item(key = "header") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Friends & Leaderboard",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.onSurface
            )
            Text(
                text = "Add study partners with their friend code and compete on focus XP, level, and study time.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceMuted
            )
        }
        }

        // My Rank & Friend Code Hero Card
        item(key = "hero_card") {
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
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = socialState.myDisplayName.ifBlank { preferences.displayName },
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Level ${preferences.level} · ${preferences.xp} XP · ${preferences.totalFocusMinutes} focus mins",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEvents,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "LVL ${preferences.level}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }

                // XP Progress toward next level
                val levelProgress = (preferences.xpInCurrentLevel.toFloat() / preferences.xpRequiredForNextLevel.coerceAtLeast(1).toFloat())
                    .coerceIn(0.08f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Next session target: ${preferences.nextSessionTargetMinutes} min",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Text(
                            text = "${preferences.currentStreak} session streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(levelProgress)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }

                // Shareable Friend Code Row
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.22f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "YOUR FRIEND CODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = socialState.myFriendCode,
                                style = StudySyncTextTokens.MonoMedium,
                                color = Color.White,
                                modifier = Modifier.testTag("my_friend_code_text")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White,
                            modifier = Modifier
                                .testTag("copy_friend_code_btn")
                                .clickable {
                                    clipboard.setText(AnnotatedString(socialState.myFriendCode))
                                    copiedNotice = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (copiedNotice) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy friend code",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (copiedNotice) "Copied" else "Copy Code",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // Add Friend by Code Card
        item(key = "add_friend_card") {
        StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Add a Study Friend",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = friendCodeInput,
                        onValueChange = { friendCodeInput = it.uppercase().take(12) },
                        placeholder = { Text("Enter friend code (e.g., SS8K4M2P)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("friend_code_input")
                    )
                    StudySyncPrimaryButton(
                        text = "Add",
                        icon = Icons.Outlined.PersonAdd,
                        testTag = "send_friend_request_btn",
                        onClick = {
                            if (friendCodeInput.isNotBlank() && !socialState.isSubmitting) {
                                onSendFriendRequest(friendCodeInput)
                                friendCodeInput = ""
                            }
                        }
                    )
                }

                AnimatedVisibility(visible = socialState.feedbackMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.successTint,
                        border = BorderStroke(1.dp, colors.success),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onDismissMessages)
                    ) {
                        Text(
                            text = socialState.feedbackMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.successText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                AnimatedVisibility(visible = socialState.errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.dangerTint,
                        border = BorderStroke(1.dp, colors.danger),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onDismissMessages)
                    ) {
                        Text(
                            text = socialState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.dangerText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
        }

        // Tabs: Friends Leaderboard | Global Leaderboard | Friends & Requests
        item(key = "social_tabs") {
        Surface(
            shape = CircleShape,
            color = colors.surfaceSubtle,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val reqCount = socialState.incomingRequests.size
                val tabs = listOf(
                    0 to "Friends Ranks (${socialState.friendsLeaderboard.size})",
                    1 to "Global (${socialState.globalLeaderboard.size})",
                    2 to if (reqCount > 0) "Friends · $reqCount new" else "Friends (${socialState.acceptedFriendships.size})"
                )
                tabs.forEach { (idx, label) ->
                    val active = socialState.selectedTab == idx
                    Surface(
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.primary else colors.surfaceSubtle,
                        modifier = Modifier
                            .testTag("social_tab_$idx")
                            .clickable { onSelectTab(idx) }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
        }

        when (socialState.selectedTab) {
            0 -> {
                val entries = socialState.friendsLeaderboard
                item(key = "friends_lb_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Friends Leaderboard", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                        Text("Compete with your accepted study friends by XP and focus minutes.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceMuted)
                    }
                }
                if (entries.isEmpty()) {
                    item(key = "friends_lb_empty") {
                        LeaderboardEmptyCard("Share your code (${socialState.myFriendCode}) or add a friend above to start competing!")
                    }
                } else {
                    itemsIndexed(items = entries, key = { _, e -> "f_${e.userId}" }) { index, entry ->
                        LeaderboardEntryRow(rank = index + 1, entry = entry, isMe = entry.userId == socialState.myUid)
                    }
                }
            }
            1 -> {
                val entries = socialState.globalLeaderboard
                item(key = "global_lb_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Global Study Leaderboard", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                        Text("Top focused students across StudySync.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceMuted)
                    }
                }
                if (entries.isEmpty()) {
                    item(key = "global_lb_empty") {
                        LeaderboardEmptyCard("Complete your first focus session to appear on the global rankings!")
                    }
                } else {
                    itemsIndexed(items = entries, key = { _, e -> "g_${e.userId}" }) { index, entry ->
                        LeaderboardEntryRow(rank = index + 1, entry = entry, isMe = entry.userId == socialState.myUid)
                    }
                }
            }
            else -> {
                item(key = "friends_manage") {
                    FriendsManageSection(
                        myUid = socialState.myUid,
                        incoming = socialState.incomingRequests,
                        outgoing = socialState.outgoingRequests,
                        accepted = socialState.acceptedFriendships,
                        onAccept = onAcceptRequest,
                        onDecline = onDeclineRequest,
                        onRemove = onRemoveFriend
                    )
                }
            }
        }
    }
}

@Composable
private fun LeaderboardEmptyCard(emptyMessage: String) {
    val colors = StudySyncTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = emptyMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceMuted,
            modifier = Modifier.padding(18.dp)
        )
    }
}

@Composable
private fun LeaderboardEntryRow(
    rank: Int,
    entry: LeaderboardEntryDoc,
    isMe: Boolean
) {
    val colors = StudySyncTheme.colors
    val rankBg = when (rank) {
        1 -> colors.warningTint
        2 -> MaterialTheme.colorScheme.primaryContainer
        3 -> colors.successTint
        else -> colors.surfaceSubtle
    }
    val rankFg = when (rank) {
        1 -> colors.warningText
        2 -> MaterialTheme.colorScheme.onPrimaryContainer
        3 -> colors.successText
        else -> colors.onSurfaceMuted
    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else colors.surface,
                        border = BorderStroke(
                            width = if (isMe) 1.5.dp else 1.dp,
                            color = if (isMe) MaterialTheme.colorScheme.primary else colors.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(rankBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#$rank",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = rankFg
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = StudySyncUtils.initialsFor(entry.displayName),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StudySyncPill(
                                        text = "Lv ${entry.level}",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "${entry.totalFocusMinutes}m focused · ${entry.sessionsCompleted} sessions",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${entry.xp} XP",
                                    style = StudySyncTextTokens.MonoMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = colors.warningText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${entry.currentStreak}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted
                                    )
                                }
                            }
                        }
                    }
}

@Composable
private fun FriendsManageSection(
    myUid: String,
    incoming: List<FriendshipDoc>,
    outgoing: List<FriendshipDoc>,
    accepted: List<FriendshipDoc>,
    onAccept: (String) -> Unit,
    onDecline: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val colors = StudySyncTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Incoming Requests
        if (incoming.isNotEmpty()) {
            StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Incoming Friend Requests (${incoming.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface
                    )
                    incoming.forEach { req ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = req.requesterName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = "Code: ${req.requesterCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onAccept(req.id) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.success),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("accept_req_${req.id}")
                                    ) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Accept")
                                    }
                                    IconButton(
                                        onClick = { onDecline(req.id) },
                                        modifier = Modifier.testTag("decline_req_${req.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Decline request from ${req.requesterName}",
                                            tint = colors.dangerText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Accepted Friends
        StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Your Study Friends (${accepted.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                if (accepted.isEmpty()) {
                    Text(
                        text = "No friends added yet. Enter a friend's code above or share yours to compete together.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceMuted
                    )
                } else {
                    accepted.forEach { friend ->
                        val name = friend.otherName(myUid)
                        val code = friend.otherCode(myUid)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = StudySyncUtils.initialsFor(name),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Column {
                                        Text(name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                        Text("Code: $code", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceMuted)
                                    }
                                }
                                IconButton(
                                    onClick = { onRemove(friend.id) },
                                    modifier = Modifier.testTag("remove_friend_${friend.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PersonRemove,
                                        contentDescription = "Remove $name",
                                        tint = colors.onSurfaceMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Outgoing Pending Requests
        if (outgoing.isNotEmpty()) {
            StudySyncCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sent Requests (${outgoing.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    outgoing.forEach { req ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(req.recipientName, style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                                Text("Pending · ${req.recipientCode}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceMuted)
                            }
                            IconButton(onClick = { onRemove(req.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Cancel request to ${req.recipientName}",
                                    tint = colors.onSurfaceMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
