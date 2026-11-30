package com.example.firebase

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleAuthOutcome {
    data class Success(val user: FirebaseUser) : GoogleAuthOutcome
    data object Cancelled : GoogleAuthOutcome
    data object NoSavedCredential : GoogleAuthOutcome
    data class Error(val message: String) : GoogleAuthOutcome
}

object GoogleAuthHelper {
    private const val TAG = "Auth"

    suspend fun attemptSilentSignIn(activity: Activity, webClientId: String): GoogleAuthOutcome {
        if (webClientId.isBlank()) {
            return GoogleAuthOutcome.Error("Google Web Client ID कॉन्फ़िगर नहीं है।")
        }
        return try {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .setServerClientId(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = credentialManager.getCredential(activity, request)
            exchangeGoogleCredential(response.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            GoogleAuthOutcome.NoSavedCredential
        } catch (_: GetCredentialCancellationException) {
            Log.w(TAG, "Silent Google Sign-In cancelled")
            GoogleAuthOutcome.Cancelled
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Silent Google Sign-In skipped: ${e.message}")
            GoogleAuthOutcome.NoSavedCredential
        } catch (e: Exception) {
            Log.e(TAG, "Silent Google Sign-In failed", e)
            GoogleAuthOutcome.NoSavedCredential
        }
    }

    suspend fun signInWithGoogle(activity: Activity, webClientId: String): GoogleAuthOutcome {
        if (webClientId.isBlank()) {
            return GoogleAuthOutcome.Error("Google Sign-In कॉन्फ़िगरेशन उपलब्ध नहीं है।")
        }
        return try {
            val credentialManager = CredentialManager.create(activity)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()
            val response = credentialManager.getCredential(activity, request)
            exchangeGoogleCredential(response.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            Log.w(TAG, "User cancelled Google Sign-In")
            GoogleAuthOutcome.Cancelled
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google Sign-In credential error", e)
            GoogleAuthOutcome.Error("Google साइन-इन पूरा नहीं हो सका। कृपया पुनः प्रयास करें।")
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            GoogleAuthOutcome.Error("साइन-इन त्रुटि: ${e.localizedMessage ?: "अज्ञात त्रुटि"}")
        }
    }

    private suspend fun exchangeGoogleCredential(credential: androidx.credentials.Credential): GoogleAuthOutcome {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return try {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(
                    googleIdTokenCredential.idToken,
                    null
                )
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                    ?: return GoogleAuthOutcome.Error("उपयोगकर्ता सत्र सत्यापित नहीं हो सका।")
                GoogleAuthOutcome.Success(user)
            } catch (e: CancellationException) {
                throw e
            } catch (e: GoogleIdTokenParsingException) {
                Log.e(TAG, "Invalid Google ID token", e)
                GoogleAuthOutcome.Error("अमान्य Google टोकन प्राप्त हुआ।")
            } catch (e: Exception) {
                Log.e(TAG, "Firebase credential exchange failed", e)
                GoogleAuthOutcome.Error("Firebase लॉगिन विफल रहा। कृपया नेटवर्क जाँचें।")
            }
        }
        return GoogleAuthOutcome.Error("असमर्थित क्रेडेंशियल प्रकार।")
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            Firebase.auth.signOut()
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state on sign-out", e)
            }
        }
    }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}
