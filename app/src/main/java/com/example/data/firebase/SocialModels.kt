package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val friendCode: String = "",
    val level: Int = 1,
    val xp: Int = 0,
    val totalFocusMinutes: Int = 0,
    val sessionsCompleted: Int = 0,
    val currentStreak: Int = 0,
    val nextSessionMinutes: Int = 25,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendCodeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val friendCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val friendCode: String = "",
    val level: Int = 1,
    val xp: Int = 0,
    val totalFocusMinutes: Int = 0,
    val sessionsCompleted: Int = 0,
    val currentStreak: Int = 0,
    val nextSessionMinutes: Int = 25,
    val visibleOnLeaderboard: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendshipDoc(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val requesterCode: String = "",
    val recipientUid: String = "",
    val recipientName: String = "",
    val recipientCode: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherUid(myUid: String): String =
        if (requesterUid == myUid) recipientUid else requesterUid

    fun otherName(myUid: String): String =
        if (requesterUid == myUid) recipientName else requesterName

    fun otherCode(myUid: String): String =
        if (requesterUid == myUid) recipientCode else requesterCode
}
