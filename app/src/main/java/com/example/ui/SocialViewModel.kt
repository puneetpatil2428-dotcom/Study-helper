package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FriendshipDoc
import com.example.data.firebase.LeaderboardEntryDoc
import com.example.data.firebase.SocialRepository
import com.example.data.preferences.UserPreferences
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SocialUiState(
    val myUid: String = "",
    val myDisplayName: String = "",
    val myEmail: String = "",
    val myFriendCode: String = "",
    val friendships: List<FriendshipDoc> = emptyList(),
    val globalLeaderboard: List<LeaderboardEntryDoc> = emptyList(),
    val isSubmitting: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
    val selectedTab: Int = 0, // 0 = Friends Leaderboard, 1 = Global Leaderboard, 2 = Friends & Requests
    val acceptedFriendships: List<FriendshipDoc> = emptyList(),
    val incomingRequests: List<FriendshipDoc> = emptyList(),
    val outgoingRequests: List<FriendshipDoc> = emptyList(),
    val friendsLeaderboard: List<LeaderboardEntryDoc> = emptyList()
)

private data class SocialLocalState(
    val isSubmitting: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
    val selectedTab: Int = 0,
    val lastSyncedName: String = ""
)

class SocialViewModel(
    appContext: Context,
    private val user: FirebaseUser
) : ViewModel() {

    private val repository = SocialRepository(appContext)
    private val localState = MutableStateFlow(
        SocialLocalState(lastSyncedName = user.displayName.orEmpty())
    )
    private val myFriendCode: String = repository.deterministicFriendCode(user.uid)

    val uiState: StateFlow<SocialUiState> = combine(
        repository.observeFriendships(),
        repository.observePublicLeaderboard(),
        localState
    ) { friendships, leaderboard, local ->
        val accepted = friendships.filter { it.status == "accepted" }
        val incoming = friendships.filter { it.status == "pending" && it.recipientUid == user.uid }
        val outgoing = friendships.filter { it.status == "pending" && it.requesterUid == user.uid }
        val allowedUids = accepted.mapTo(HashSet(accepted.size + 1)) { it.otherUid(user.uid) }.apply {
            add(user.uid)
        }
        val friendsBoard = leaderboard.filter { it.userId in allowedUids }

        SocialUiState(
            myUid = user.uid,
            myDisplayName = local.lastSyncedName.ifBlank { user.displayName ?: "StudySync Student" },
            myEmail = user.email.orEmpty(),
            myFriendCode = myFriendCode,
            friendships = friendships,
            globalLeaderboard = leaderboard,
            isSubmitting = local.isSubmitting,
            feedbackMessage = local.feedbackMessage,
            errorMessage = local.errorMessage,
            selectedTab = local.selectedTab,
            acceptedFriendships = accepted,
            incomingRequests = incoming,
            outgoingRequests = outgoing,
            friendsLeaderboard = friendsBoard
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(0L),
        initialValue = SocialUiState(
            myUid = user.uid,
            myDisplayName = user.displayName ?: "StudySync Student",
            myEmail = user.email.orEmpty(),
            myFriendCode = myFriendCode
        )
    )

    fun selectTab(tab: Int) {
        localState.update { it.copy(selectedTab = tab, feedbackMessage = null, errorMessage = null) }
    }

    fun dismissMessages() {
        localState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun syncUserStats(prefs: UserPreferences) {
        val chosenName = prefs.displayName.takeIf { it.isNotBlank() && it != "Student" && it != "Maya Lin" }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: prefs.displayName
        localState.update { it.copy(lastSyncedName = chosenName) }
        viewModelScope.launch {
            repository.ensureUserProvisioned(
                displayName = chosenName,
                email = user.email.orEmpty(),
                level = prefs.level,
                xp = prefs.xp,
                totalFocusMinutes = prefs.totalFocusMinutes,
                sessionsCompleted = prefs.focusSessionsCompleted,
                currentStreak = prefs.currentStreak,
                nextSessionMinutes = prefs.nextSessionTargetMinutes,
                visibleOnLeaderboard = prefs.visibleOnLeaderboard
            )
        }
    }

    fun sendFriendRequest(code: String) {
        val cleanedCode = code.trim().uppercase()
        val alreadyExists = uiState.value.friendships.any { f ->
            f.otherCode(user.uid).equals(cleanedCode, ignoreCase = true) && f.status != "declined"
        }
        if (alreadyExists) {
            localState.update {
                it.copy(errorMessage = "You already have a connection or pending request with $cleanedCode.")
            }
            return
        }

        localState.update { it.copy(isSubmitting = true, feedbackMessage = null, errorMessage = null) }
        viewModelScope.launch {
            val res = repository.sendFriendRequestByCode(
                rawCode = cleanedCode,
                myDisplayName = uiState.value.myDisplayName
            )
            res.fold(
                onSuccess = { msg ->
                    localState.update { it.copy(isSubmitting = false, feedbackMessage = msg) }
                },
                onFailure = { err ->
                    localState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Could not send friend request."
                        )
                    }
                }
            )
        }
    }

    fun respondToRequest(friendshipId: String, accept: Boolean) {
        localState.update { it.copy(isSubmitting = true, feedbackMessage = null, errorMessage = null) }
        viewModelScope.launch {
            val res = repository.respondToFriendRequest(friendshipId, accept)
            res.fold(
                onSuccess = {
                    localState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = if (accept) "Friend request accepted!" else "Request declined."
                        )
                    }
                },
                onFailure = { err ->
                    localState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Action failed."
                        )
                    }
                }
            )
        }
    }

    fun removeFriend(friendshipId: String) {
        localState.update { it.copy(isSubmitting = true, feedbackMessage = null, errorMessage = null) }
        viewModelScope.launch {
            val res = repository.removeFriendship(friendshipId)
            res.fold(
                onSuccess = {
                    localState.update {
                        it.copy(isSubmitting = false, feedbackMessage = "Connection removed.")
                    }
                },
                onFailure = { err ->
                    localState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Could not remove friend."
                        )
                    }
                }
            )
        }
    }
}
