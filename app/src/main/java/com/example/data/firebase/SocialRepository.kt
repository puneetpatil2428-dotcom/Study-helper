package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.Locale

private const val LOW_RAM_CACHE_BYTES = 10L * 1024L * 1024L // 10 MB cap instead of 100 MB default

class SocialRepository(context: Context) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    ).apply {
        try {
            firestoreSettings = firestoreSettings {
                setLocalCacheSettings(
                    persistentCacheSettings {
                        setSizeBytes(LOW_RAM_CACHE_BYTES)
                    }
                )
            }
        } catch (e: IllegalStateException) {
            // Firestore instance already started with settings; safe to ignore on subsequent repo creation.
            Log.d("SocialRepository", "Firestore settings already initialized")
        }
    }

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid ?: throw IllegalStateException("User is not signed in.")

    fun deterministicFriendCode(uid: String): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray())
        val sb = StringBuilder("SS")
        for (i in 0 until 6) {
            val idx = (digest[i].toInt() and 0xFF) % alphabet.length
            sb.append(alphabet[idx])
        }
        return sb.toString()
    }

    private fun deterministicPairId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA, uidB).sorted()
        return "${sorted[0]}_${sorted[1]}"
    }

    suspend fun ensureUserProvisioned(
        displayName: String,
        email: String,
        level: Int,
        xp: Int,
        totalFocusMinutes: Int,
        sessionsCompleted: Int,
        currentStreak: Int,
        nextSessionMinutes: Int,
        visibleOnLeaderboard: Boolean
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val safeName = displayName.trim().ifEmpty { "StudySync Student" }.take(60)
        val safeEmail = email.trim().take(120)
        val friendCode = deterministicFriendCode(uid)

        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "friendCode" to friendCode,
                    "level" to level.coerceIn(1, 500),
                    "xp" to xp.coerceIn(0, 10_000_000),
                    "totalFocusMinutes" to totalFocusMinutes.coerceIn(0, 10_000_000),
                    "sessionsCompleted" to sessionsCompleted.coerceIn(0, 1_000_000),
                    "currentStreak" to currentStreak.coerceIn(0, 10_000),
                    "nextSessionMinutes" to nextSessionMinutes.coerceIn(5, 180),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profilePayload).await()
            } else {
                userRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "level" to level.coerceIn(1, 500),
                        "xp" to xp.coerceIn(0, 10_000_000),
                        "totalFocusMinutes" to totalFocusMinutes.coerceIn(0, 10_000_000),
                        "sessionsCompleted" to sessionsCompleted.coerceIn(0, 1_000_000),
                        "currentStreak" to currentStreak.coerceIn(0, 10_000),
                        "nextSessionMinutes" to nextSessionMinutes.coerceIn(5, 180),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val codeRef = db.collection("friendCodes").document(friendCode)
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                codeRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "friendCode" to friendCode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                codeRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val lbRef = db.collection("leaderboard").document(uid)
            val lbSnap = lbRef.get().await()
            if (!lbSnap.exists()) {
                lbRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "friendCode" to friendCode,
                        "level" to level.coerceIn(1, 500),
                        "xp" to xp.coerceIn(0, 10_000_000),
                        "totalFocusMinutes" to totalFocusMinutes.coerceIn(0, 10_000_000),
                        "sessionsCompleted" to sessionsCompleted.coerceIn(0, 1_000_000),
                        "currentStreak" to currentStreak.coerceIn(0, 10_000),
                        "nextSessionMinutes" to nextSessionMinutes.coerceIn(5, 180),
                        "visibleOnLeaderboard" to visibleOnLeaderboard,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                lbRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "friendCode" to friendCode,
                        "level" to level.coerceIn(1, 500),
                        "xp" to xp.coerceIn(0, 10_000_000),
                        "totalFocusMinutes" to totalFocusMinutes.coerceIn(0, 10_000_000),
                        "sessionsCompleted" to sessionsCompleted.coerceIn(0, 1_000_000),
                        "currentStreak" to currentStreak.coerceIn(0, 10_000),
                        "nextSessionMinutes" to nextSessionMinutes.coerceIn(5, 180),
                        "visibleOnLeaderboard" to visibleOnLeaderboard,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(friendCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    fun observeFriendships(): Flow<List<FriendshipDoc>> {
        val uid = requireUserId()
        return db.collection("friendships")
            .whereArrayContains("participantUids", uid)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        FriendshipDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { err ->
                if (err is CancellationException) {
                    val cause = err.cause
                    if (cause is FirebaseFirestoreException) {
                        handleFirestoreError(cause, OperationType.LIST, "friendships")
                    }
                    throw err
                }
                handleFirestoreError(err, OperationType.LIST, "friendships")
                emit(emptyList())
            }
    }

    fun observePublicLeaderboard(): Flow<List<LeaderboardEntryDoc>> {
        requireUserId()
        return db.collection("leaderboard")
            .whereEqualTo("visibleOnLeaderboard", true)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        LeaderboardEntryDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedWith(
                    compareByDescending<LeaderboardEntryDoc> { it.xp }
                        .thenByDescending { it.totalFocusMinutes }
                        .thenByDescending { it.level }
                )
            }
            .catch { err ->
                if (err is CancellationException) {
                    val cause = err.cause
                    if (cause is FirebaseFirestoreException) {
                        handleFirestoreError(cause, OperationType.LIST, "leaderboard")
                    }
                    throw err
                }
                handleFirestoreError(err, OperationType.LIST, "leaderboard")
                emit(emptyList())
            }
    }

    suspend fun sendFriendRequestByCode(
        rawCode: String,
        myDisplayName: String
    ): Result<String> {
        val myUid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val code = rawCode.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")
        if (code.length !in 6..12) {
            return Result.failure(IllegalArgumentException("Enter a valid 8-character friend code (e.g., SS8K4M2P)."))
        }
        val myCode = deterministicFriendCode(myUid)
        if (code == myCode) {
            return Result.failure(IllegalArgumentException("That is your own friend code."))
        }

        return try {
            val codeSnap = db.collection("friendCodes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("No student found with friend code $code."))
            }
            val target = codeSnap.toObject(
                FriendCodeDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Friend profile could not be read."))

            if (target.userId == myUid) {
                return Result.failure(IllegalArgumentException("You cannot add yourself as a friend."))
            }

            val pairId = deterministicPairId(myUid, target.userId)
            val friendshipRef = db.collection("friendships").document(pairId)

            val payload = mapOf(
                "requesterUid" to myUid,
                "requesterName" to myDisplayName.trim().ifEmpty { "StudySync Student" }.take(60),
                "requesterCode" to myCode,
                "recipientUid" to target.userId,
                "recipientName" to target.displayName.ifEmpty { "Student" }.take(60),
                "recipientCode" to target.friendCode,
                "participantUids" to listOf(myUid, target.userId),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            friendshipRef.set(payload).await()
            Result.success("Friend request sent to ${target.displayName}!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friendships")
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(friendshipId: String, accept: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("friendships").document(friendshipId).update(
                mapOf(
                    "status" to if (accept) "accepted" else "declined",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friendships/$friendshipId")
            Result.failure(e)
        }
    }

    suspend fun removeFriendship(friendshipId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("friendships").document(friendshipId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "friendships/$friendshipId")
            Result.failure(e)
        }
    }
}
