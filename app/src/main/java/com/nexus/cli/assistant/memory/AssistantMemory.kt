package com.nexus.cli.assistant.memory

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** A single user-approved memory item. Content is stored locally before cloud sync. */
@Entity(
    tableName = "assistant_memories",
    indices = [Index(value = ["updatedAt"]), Index(value = ["syncState"]), Index(value = ["ownerUid", "syncState"])]
)
data class AssistantMemory(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val category: String = "general",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    /** Null means device-local only; non-null records belong to one Firebase UID. */
    val ownerUid: String? = null,
    /** 0 = pending cloud sync, 1 = synchronized */
    val syncState: Int = 0
)

@Dao
interface AssistantMemoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(memory: AssistantMemory)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(memories: List<AssistantMemory>)

    @Query("SELECT * FROM assistant_memories WHERE deletedAt IS NULL AND (ownerUid IS NULL OR ownerUid = :ownerUid) ORDER BY updatedAt DESC")
    fun observeActive(ownerUid: String?): Flow<List<AssistantMemory>>

    @Query("SELECT * FROM assistant_memories WHERE deletedAt IS NULL AND (ownerUid IS NULL OR ownerUid = :ownerUid) ORDER BY updatedAt DESC")
    suspend fun getActive(ownerUid: String?): List<AssistantMemory>

    @Query("SELECT * FROM assistant_memories WHERE syncState = 0 AND ownerUid = :ownerUid ORDER BY updatedAt ASC")
    suspend fun getPendingSync(ownerUid: String): List<AssistantMemory>

    @Query("SELECT * FROM assistant_memories WHERE ownerUid = :ownerUid")
    suspend fun getAllForAccount(ownerUid: String): List<AssistantMemory>

    @Query("UPDATE assistant_memories SET ownerUid = :ownerUid, syncState = 0 WHERE ownerUid IS NULL AND deletedAt IS NULL")
    suspend fun attachLocalMemoriesToAccount(ownerUid: String)

    @Query("UPDATE assistant_memories SET syncState = 1 WHERE id = :id")
    suspend fun markSynced(id: String)

    @Query("SELECT * FROM assistant_memories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AssistantMemory?
}

@Database(entities = [AssistantMemory::class], version = 1, exportSchema = false)
abstract class AssistantMemoryDatabase : RoomDatabase() {
    abstract fun memoryDao(): AssistantMemoryDao

    companion object {
        @Volatile private var instance: AssistantMemoryDatabase? = null

        fun getInstance(context: Context): AssistantMemoryDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AssistantMemoryDatabase::class.java,
                    "nexus_assistant_memory.db"
                ).build().also { instance = it }
            }
    }
}
