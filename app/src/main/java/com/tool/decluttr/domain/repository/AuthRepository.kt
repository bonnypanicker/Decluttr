package com.tool.decluttr.domain.repository

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val isUserLoggedIn: Flow<Boolean>
    val currentUserEmail: Flow<String?>

    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String? = null): Result<Unit>
    suspend fun signUp(email: String, password: String): Result<Unit>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>

    /**
     * Reauthenticates with a fresh Google ID token, then erases the account and
     * the collections under `users/{uid}` on the device.
     *
     * Deliberately leaves the local session alone: the caller clears cached
     * data while it still knows the uid, then signs out.
     */
    suspend fun deleteAccount(idToken: String, rawNonce: String? = null): DeleteAccountResult

    suspend fun signOut()
}

/**
 * Outcome of [AuthRepository.deleteAccount], classified so the UI can say
 * something useful without knowing which Firebase exception was thrown.
 */
sealed interface DeleteAccountResult {
    data object Success : DeleteAccountResult

    /** The account proven by Google is not the account that is signed in. */
    data object WrongAccount : DeleteAccountResult

    /** The session is too old, or the credential was rejected. */
    data object SignInRequired : DeleteAccountResult

    /** The auth record is already gone. */
    data object AccountMissing : DeleteAccountResult

    data object Offline : DeleteAccountResult

    data class Failed(val cause: Throwable) : DeleteAccountResult
}
