package com.nexus.cli.assistant.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.SetOptions
import com.nexus.cli.assistant.memory.AssistantMemory
import com.nexus.cli.assistant.memory.AssistantMemoryDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Two-way Room <-> Firestore sync, isolated by Firebase UID. */
class MemorySyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!NexusFirebase.initialize(applicationContext)) return@withContext Result.success()
        val auth = NexusFirebase.auth(applicationContext) ?: return@withContext Result.success()
        val uid = auth.currentUser?.uid ?: return@withContext Result.success()
        val firestore = NexusFirebase.firestore(applicationContext) ?: return@withContext Result.retry()
        val dao = AssistantMemoryDatabase.getInstance(applicationContext).memoryDao()
        val collection = firestore.collection("users").document(uid).collection("memories")

        try {
            val localRecords = dao.getAllForAccount(uid).associateBy { it.id }.toMutableMap()
            val remoteDocuments = Tasks.await(collection.get()).documents
            // Reconcile remote records first. Newer updatedAt wins; local pending changes
            // are uploaded below unless the remote version is newer.
            for (document in remoteDocuments) {
                val remote = document.toMemory(uid) ?: continue
                val local = localRecords[remote.id]
                when {
                    local == null -> {
                        dao.upsert(remote.copy(syncState = 1))
                        localRecords[remote.id] = remote.copy(syncState = 1)
                    }
                    remote.updatedAt > local.updatedAt -> {
                        dao.upsert(remote.copy(syncState = 1))
                        localRecords[remote.id] = remote.copy(syncState = 1)
                    }
                    else -> Unit
                }
            }

            // Upload local changes that are still newer or do not exist remotely.
            val pending = dao.getPendingSync(uid)
            for (memory in pending) {
                val remote = remoteDocuments.firstOrNull { it.id == memory.id }?.toMemory(uid)
                if (remote != null && remote.updatedAt > memory.updatedAt) continue
                val payload = hashMapOf(
                    "id" to memory.id,
                    "title" to memory.title,
                    "content" to memory.content,
                    "category" to memory.category,
                    "createdAt" to memory.createdAt,
                    "updatedAt" to memory.updatedAt,
                    "deletedAt" to memory.deletedAt
                )
                // Deletions are tombstones, not hard deletes, so other devices can learn about them.
                Tasks.await(collection.document(memory.id).set(payload, SetOptions.merge()))
                dao.markSynced(memory.id)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun DocumentSnapshot.toMemory(uid: String): AssistantMemory? {
        val idValue = getString("id") ?: id
        val titleValue = getString("title") ?: ""
        val contentValue = getString("content") ?: ""
        val categoryValue = getString("category") ?: "general"
        val created = getLong("createdAt") ?: return null
        val updated = getLong("updatedAt") ?: created
        val deleted = getLong("deletedAt")
        if (idValue.isBlank() || titleValue.isBlank()) return null
        return AssistantMemory(
            id = idValue,
            title = titleValue,
            content = contentValue,
            category = categoryValue,
            createdAt = created,
            updatedAt = updated,
            deletedAt = deleted,
            ownerUid = uid,
            syncState = 1
        )
    }
}
