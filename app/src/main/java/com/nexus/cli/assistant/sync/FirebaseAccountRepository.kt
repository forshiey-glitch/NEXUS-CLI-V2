package com.nexus.cli.assistant.sync

import android.content.Context
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await

/** Email/password account API. Call from a coroutine; never store passwords in NEXUS. */
class FirebaseAccountRepository(context: Context) {
    private val appContext = context.applicationContext
    private val auth = NexusFirebase.auth(appContext)

    val isAvailable: Boolean get() = auth != null
    val currentUser: FirebaseUser? get() = auth?.currentUser

    suspend fun register(email: String, password: String): FirebaseUser {
        require(email.isNotBlank()) { "Email tidak boleh kosong" }
        require(password.length >= 8) { "Kata sandi minimal 8 karakter" }
        val firebaseAuth = checkNotNull(auth) { "Firebase belum dikonfigurasi" }
        val user = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await().user
            ?: error("Firebase tidak mengembalikan akun")
        MemorySyncScheduler.enqueue(appContext)
        return user
    }

    suspend fun signIn(email: String, password: String): FirebaseUser {
        val firebaseAuth = checkNotNull(auth) { "Firebase belum dikonfigurasi" }
        val user = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await().user
            ?: error("Login tidak menghasilkan akun")
        MemorySyncScheduler.enqueue(appContext)
        return user
    }

    fun signOut() {
        auth?.signOut()
    }
}
