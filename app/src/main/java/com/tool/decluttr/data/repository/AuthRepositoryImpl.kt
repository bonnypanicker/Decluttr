package com.tool.decluttr.data.repository

import android.content.Context
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.tool.decluttr.domain.repository.AuthRepository
import com.tool.decluttr.domain.repository.DeleteAccountResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.io.IOException
import javax.inject.Inject
import javax.inject.Provider

class AuthRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authProvider: Provider<FirebaseAuth>,
    private val firestoreProvider: Provider<FirebaseFirestore>
) : AuthRepository {

    override val isUserLoggedIn: Flow<Boolean> = callbackFlow {
        val auth = firebaseAuthOrNull()
        if (auth == null) {
            trySend(false)
            close()
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser != null)
        }
        auth.addAuthStateListener(listener)
        // Initial state
        trySend(auth.currentUser != null)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override val currentUserEmail: Flow<String?> = callbackFlow {
        val auth = firebaseAuthOrNull()
        if (auth == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.email)
        }
        auth.addAuthStateListener(listener)
        // Initial state
        trySend(auth.currentUser?.email)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signIn(email: String, password: String): Result<Unit> {
        return try {
            val auth = firebaseAuthOrNull()
                ?: return Result.failure(IllegalStateException("Firebase Auth is not configured"))
            auth.signInWithEmailAndPassword(email, password).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String?): Result<Unit> {
        return try {
            val auth = firebaseAuthOrNull()
                ?: return Result.failure(IllegalStateException("Firebase Auth is not configured"))
            val credential = GoogleAuthProvider.getCredential(idToken, rawNonce)
            auth.signInWithCredential(credential).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signUp(email: String, password: String): Result<Unit> {
        return try {
            val auth = firebaseAuthOrNull()
                ?: return Result.failure(IllegalStateException("Firebase Auth is not configured"))
            auth.createUserWithEmailAndPassword(email, password).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            val auth = firebaseAuthOrNull()
                ?: return Result.failure(IllegalStateException("Firebase Auth is not configured"))
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAccount(idToken: String, rawNonce: String?): DeleteAccountResult {
        val auth = firebaseAuthOrNull()
            ?: return DeleteAccountResult.SignInRequired
        val user = auth.currentUser
            ?: return DeleteAccountResult.SignInRequired
        val firestore = firestoreOrNull()
            ?: return DeleteAccountResult.Failed(IllegalStateException("Firebase Firestore is not configured"))

        return try {
            // Every write below, and the account delete itself, is refused for a
            // session that is not recent. Proving the account holder first also
            // keeps the archive intact if they walk away: the snippet this
            // replaced erased Firestore and only then discovered it could not
            // delete the account.
            user.reauthenticate(GoogleAuthProvider.getCredential(idToken, rawNonce)).await()

            // Firestore retries writes while offline, so a dead connection would
            // otherwise leave the row saying "Deleting…" indefinitely. The
            // timeout covers only the data, never the account delete below.
            withTimeout(DELETE_CLOUD_DATA_TIMEOUT_MS) {
                deleteCloudData(firestore, user.uid)
            }

            // The last step, so no data is lost while the account still exists.
            user.delete().await()
            DeleteAccountResult.Success
        } catch (e: TimeoutCancellationException) {
            DeleteAccountResult.Offline
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            classifyDeletionError(e)
        }
    }

    /**
     * Firestore does not cascade a document delete into its subcollections, and
     * the client SDK has no recursive delete, so each known collection is read
     * and deleted in batches.
     *
     * Entitlements go first: they are the only path the client is not normally
     * allowed to write (`firestore.rules` restricts them to the backend), so a
     * missing rules deploy fails before anything else has been erased.
     */
    private suspend fun deleteCloudData(firestore: FirebaseFirestore, uid: String) {
        val userDoc = firestore.collection(USERS_COLLECTION).document(uid)
        for (collection in USER_COLLECTIONS) {
            val documents = userDoc.collection(collection).get().await().documents
            documents.chunked(FIRESTORE_BATCH_LIMIT).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { document -> batch.delete(document.reference) }
                batch.commit().await()
            }
        }
        // The parent user document is deliberately left alone: this client never
        // writes it, and `firestore.rules` forbids writing it, so deleting it
        // would fail after the data was already gone.
    }

    override suspend fun signOut() {
        firebaseAuthOrNull()?.signOut()
    }

    private fun classifyDeletionError(error: Exception): DeleteAccountResult = when {
        error is FirebaseAuthException && error.errorCode == ERROR_USER_MISMATCH ->
            DeleteAccountResult.WrongAccount
        error is FirebaseAuthRecentLoginRequiredException -> DeleteAccountResult.SignInRequired
        error is FirebaseAuthInvalidUserException -> DeleteAccountResult.AccountMissing
        error is FirebaseNetworkException -> DeleteAccountResult.Offline
        error is IOException -> DeleteAccountResult.Offline
        else -> {
            com.tool.decluttr.DecluttrApp.recordExceptionIfAvailable(context, error)
            DeleteAccountResult.Failed(error)
        }
    }

    private fun firebaseAuthOrNull(): FirebaseAuth? {
        if (FirebaseApp.getApps(context).isEmpty()) {
            return null
        }
        return runCatching { authProvider.get() }.getOrNull()
    }

    private fun firestoreOrNull(): FirebaseFirestore? {
        if (FirebaseApp.getApps(context).isEmpty()) {
            return null
        }
        return runCatching { firestoreProvider.get() }.getOrNull()
    }

    private companion object {
        const val USERS_COLLECTION = "users"

        // Entitlements first, for the reason given on deleteCloudData.
        val USER_COLLECTIONS = listOf("entitlements", "apps", "app_deletes", "wishlist")

        // Firestore accepts at most 500 operations in one batch.
        const val FIRESTORE_BATCH_LIMIT = 500

        // Long enough for a slow connection, short enough that the row does not
        // sit on "Deleting…" forever when the device is offline.
        const val DELETE_CLOUD_DATA_TIMEOUT_MS = 60_000L

        // Firebase Auth's error code when reauthentication proves a different
        // Google account than the one currently signed in.
        const val ERROR_USER_MISMATCH = "ERROR_USER_MISMATCH"
    }
}
