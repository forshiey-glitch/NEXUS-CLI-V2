package com.nexus.cli.assistant.sync

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nexus.cli.BuildConfig

/** Firebase is optional: NEXUS remains usable when these values are not configured. */
object NexusFirebase {
    fun isConfigured(): Boolean = BuildConfig.NEXUS_FIREBASE_API_KEY.isNotBlank() &&
            BuildConfig.NEXUS_FIREBASE_APP_ID.isNotBlank() &&
            BuildConfig.NEXUS_FIREBASE_PROJECT_ID.isNotBlank() &&
            BuildConfig.NEXUS_FIREBASE_SENDER_ID.isNotBlank()

    fun initialize(context: Context): Boolean {
        if (!isConfigured()) return false
        return try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setApiKey(BuildConfig.NEXUS_FIREBASE_API_KEY)
                    .setApplicationId(BuildConfig.NEXUS_FIREBASE_APP_ID)
                    .setProjectId(BuildConfig.NEXUS_FIREBASE_PROJECT_ID)
                    .setGcmSenderId(BuildConfig.NEXUS_FIREBASE_SENDER_ID)
                    .setStorageBucket(BuildConfig.NEXUS_FIREBASE_STORAGE_BUCKET.takeIf { it.isNotBlank() })
                    .build()
                FirebaseApp.initializeApp(context.applicationContext, options)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun auth(context: Context): FirebaseAuth? =
        if (initialize(context)) FirebaseAuth.getInstance() else null

    fun firestore(context: Context): FirebaseFirestore? =
        if (initialize(context)) FirebaseFirestore.getInstance() else null
}
