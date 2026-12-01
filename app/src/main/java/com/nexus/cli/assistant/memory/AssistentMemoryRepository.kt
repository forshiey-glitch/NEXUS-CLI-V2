package com.nexus.cli.assistant.memory

import android.content.Context
import com.nexus.cli.assistant.sync.MemorySyncScheduler
import com.nexus.cli.assistant.sync.NexusFirebase
import kotlinx.coroutines.flow.Flow

class AssistantMemoryRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = AssistantMemoryDatabase.getInstance(appContext).memoryDao()

    private fun currentUid(): String? = NexusFirebase.auth(appContext)?.currentUser?.uid

    fun observeMemories(): Flow<List<AssistantMemory>> = dao.observeActive(currentUid())

    /** Save only information the user explicitly asks NEXUS to remember. */
    suspend fun remember(title: String, content: String, category: String = "general"): AssistantMemory {
        require(title.isNotBlank()) { "Judul memori tidak boleh kosong" }
        require(content.isNotBlank()) { "Isi memori tidak boleh kosong" }
        require(title.length <= 120) { "Judul maksimal 120 karakter" }
        require(content.length <= 10000) { "Isi memori maksimal 10.000 karakter" }
        require(category.length <= 60) { "Kategori maksimal 60 karakter" }
        val now = System.currentTimeMillis()
        val item = AssistantMemory(
            title = title.trim(),
            content = content.trim(),
            category = category.trim().ifBlank { "general" },
            createdAt = now,
            updatedAt = now,
            ownerUid = currentUid()
        )
        dao.upsert(item)
        MemorySyncScheduler.enqueue(appContext)
        return item
    }

    suspend fun delete(id: String) {
        val old = dao.getById(id) ?: return
        val now = System.currentTimeMillis()
        dao.upsert(old.copy(deletedAt = now, updatedAt = now, syncState = 0))
        MemorySyncScheduler.enqueue(appContext)
    }

    suspend fun getMemories(): List<AssistantMemory> = dao.getActive(currentUid())

    /** Explicit opt-in: assign device-only memories to the currently signed-in cloud account. */
    suspend fun attachDeviceMemoriesToCurrentAccount() {
        val uid = currentUid() ?: error("Login Firebase diperlukan")
        dao.attachLocalMemoriesToAccount(uid)
        MemorySyncScheduler.enqueue(appContext)
    }
}
