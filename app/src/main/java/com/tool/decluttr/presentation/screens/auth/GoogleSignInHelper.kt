package com.tool.decluttr.presentation.screens.auth

// Tries native Credential Manager first; falls back to web-based OAuthProvider sign-in.

import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.fragment.app.FragmentActivity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

object GoogleSignInHelper {

    sealed interface Result {
        data class NativeToken(val idToken: String, val rawNonce: String) : Result
        data object WebSignedIn : Result
        data object Canceled : Result
        data class Failed(val error: Throwable) : Result
    }

    sealed interface TokenResult {
        data class Token(val idToken: String, val rawNonce: String) : TokenResult
        data object Canceled : TokenResult
        data class Failed(val error: Throwable) : TokenResult
    }

    suspend fun signIn(
        activity: FragmentActivity,
        credentialManager: CredentialManager,
        serverClientId: String
    ): Result {
        return when (val nativeResult = requestIdToken(activity, credentialManager, serverClientId)) {
            is TokenResult.Token -> Result.NativeToken(nativeResult.idToken, nativeResult.rawNonce)
            TokenResult.Canceled -> Result.Canceled
            is TokenResult.Failed -> signInWithWebFallback(activity)
        }
    }

    /**
     * Requests a fresh Google ID token without touching the signed-in session.
     *
     * Sign-in and reauthentication (before a sensitive action such as account
     * deletion) both use this. Reauthentication must not fall back to the web
     * OAuth flow: that starts a new sign-in instead of proving the current
     * account, so callers get [TokenResult.Failed] and can ask the user to retry.
     *
     * [preferAuthorizedAccounts] narrows the account picker to accounts already
     * used on this device, which is what a reauthentication wants.
     */
    suspend fun requestIdToken(
        activity: FragmentActivity,
        credentialManager: CredentialManager,
        serverClientId: String,
        preferAuthorizedAccounts: Boolean = false
    ): TokenResult {
        return try {
            val rawNonce = UUID.randomUUID().toString()
            val hashedNonce = sha256(rawNonce)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(serverClientId)
                .setFilterByAuthorizedAccounts(preferAuthorizedAccounts)
                .setAutoSelectEnabled(false)
                .setNonce(hashedNonce)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(
                context = activity,
                request = request
            )
            val credential = result.credential
            if (
                credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                TokenResult.Token(googleCredential.idToken, rawNonce)
            } else {
                TokenResult.Failed(IllegalStateException("Unsupported Google credential type"))
            }
        } catch (_: GetCredentialCancellationException) {
            TokenResult.Canceled
        } catch (e: GoogleIdTokenParsingException) {
            TokenResult.Failed(e)
        } catch (e: Exception) {
            TokenResult.Failed(e)
        }
    }

    /**
     * A token for the account that is already signed in.
     *
     * Starts with the accounts registered with Credential Manager, then widens
     * the picker for users who first signed in through the web fallback. A
     * different account is not a failure here: reauthentication rejects the
     * mismatch and the UI says which account to use.
     */
    suspend fun reauthenticateToken(
        activity: FragmentActivity,
        credentialManager: CredentialManager,
        serverClientId: String
    ): TokenResult {
        val preferred = requestIdToken(
            activity,
            credentialManager,
            serverClientId,
            preferAuthorizedAccounts = true
        )
        if (preferred !is TokenResult.Failed) return preferred
        return requestIdToken(activity, credentialManager, serverClientId)
    }

    private suspend fun signInWithWebFallback(activity: FragmentActivity): Result {
        return try {
            if (FirebaseApp.getApps(activity.applicationContext).isEmpty()) {
                return Result.Failed(IllegalStateException("Firebase Auth is not configured"))
            }
            val auth = FirebaseAuth.getInstance()
            val provider = OAuthProvider.newBuilder(GoogleAuthProvider.PROVIDER_ID)
                .setScopes(listOf("email", "profile"))
                .build()
            val pending = auth.pendingAuthResult
            if (pending != null) {
                pending.await()
            } else {
                auth.startActivityForSignInWithProvider(activity, provider).await()
            }
            Result.WebSignedIn
        } catch (e: Exception) {
            Result.Failed(e)
        }
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.joinToString(separator = "") { "%02x".format(it) }
    }
}
