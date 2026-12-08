package com.example.data.firebase

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleAuthOutcome {
    data class Success(val user: FirebaseUser) : GoogleAuthOutcome
    data object Cancelled : GoogleAuthOutcome
    data object NoSavedCredentials : GoogleAuthOutcome
    data class Error(val message: String) : GoogleAuthOutcome
}

class GoogleAuthHelper(private val context: Context) {
    private val credentialManager: CredentialManager by lazy { CredentialManager.create(context) }

    private fun webClientId(): String = context.getString(R.string.default_web_client_id)

    suspend fun signInWithGoogle(activityContext: Context): GoogleAuthOutcome {
        return try {
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId())
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val result = credentialManager.getCredential(
                context = activityContext,
                request = request
            )
            exchangeGoogleCredential(result.credential)
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google sign-in cancelled by user", e)
            GoogleAuthOutcome.Cancelled
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google account available on device", e)
            GoogleAuthOutcome.NoSavedCredentials
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Google sign-in credential error: ${e.message}", e)
            GoogleAuthOutcome.Error(e.message ?: "Google Sign-In failed. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google sign-in unexpected error: ${e.message}", e)
            GoogleAuthOutcome.Error(e.message ?: "Sign-in failed. Please try again.")
        }
    }

    private suspend fun exchangeGoogleCredential(credential: androidx.credentials.Credential): GoogleAuthOutcome {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(
                googleIdTokenCredential.idToken,
                null
            )
            val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
            val user = authResult.user
            return if (user != null) {
                GoogleAuthOutcome.Success(user)
            } else {
                GoogleAuthOutcome.Error("Authentication succeeded but user profile was empty.")
            }
        }
        return GoogleAuthOutcome.Error("Unsupported credential type returned.")
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Could not clear credential state: ${e.message}")
            }
            runCatching { Firebase.auth.signOut() }
        }
    }
}
