package com.ingram.yardhop.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String
)

class AuthManager(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun currentUser(): AuthUser? = auth.currentUser?.toAuthUser()

    fun observeAuthState(): Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toAuthUser())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toAuthUser())
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> = runCatching {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        result.user?.toAuthUser() ?: error("Sign in failed. Please check your credentials.")
    }

    suspend fun signUpWithEmail(displayName: String, email: String, password: String): Result<AuthUser> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Account creation failed.")
        val cleanName = displayName.trim().ifBlank { email.substringBefore("@") }
        val profileUpdate = UserProfileChangeRequest.Builder()
            .setDisplayName(cleanName)
            .build()
        user.updateProfile(profileUpdate).await()
        AuthUser(uid = user.uid, email = user.email.orEmpty(), displayName = cleanName)
    }

    fun signOut() {
        auth.signOut()
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun deleteAccountAndAllData(repository: FirestoreSaleRepository): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        repository.deleteAllUserData(user.uid)
        user.delete().await()
    }

    private fun FirebaseUser.toAuthUser(): AuthUser = AuthUser(
        uid = uid,
        email = email.orEmpty(),
        displayName = displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore("@") ?: "Neighbor"
    )
}
