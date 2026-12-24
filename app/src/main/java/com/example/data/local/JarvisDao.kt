package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface JarvisDao {

    // Conversation History
    @Query("SELECT * FROM conversation_messages ORDER BY timestamp ASC, id ASC")
    fun observeMessages(): Flow<List<ConversationMessageEntity>>

    @Query("SELECT * FROM conversation_messages ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int): List<ConversationMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ConversationMessageEntity): Long

    @Query("DELETE FROM conversation_messages WHERE id = :id")
    suspend fun deleteMessageById(id: Long)

    @Query("DELETE FROM conversation_messages")
    suspend fun clearAllMessages()

    @Query("DELETE FROM conversation_messages WHERE id IN (:ids)")
    suspend fun deleteMessagesByIds(ids: List<Long>)

    // Categorized Local Memories
    @Query("SELECT * FROM memory_records ORDER BY timestamp DESC, id DESC")
    fun observeAllMemories(): Flow<List<MemoryRecordEntity>>

    @Query("SELECT * FROM memory_records WHERE category = :category ORDER BY timestamp DESC")
    fun observeMemoriesByCategory(category: String): Flow<List<MemoryRecordEntity>>

    @Query("SELECT * FROM memory_records WHERE approvedByUser = 1 ORDER BY timestamp DESC")
    suspend fun getApprovedMemories(): List<MemoryRecordEntity>

    @Query("SELECT COUNT(*) FROM memory_records")
    suspend fun countMemories(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(record: MemoryRecordEntity): Long

    @Update
    suspend fun updateMemory(record: MemoryRecordEntity)

    @Query("DELETE FROM memory_records WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    // Assistant Configuration
    @Query("SELECT * FROM assistant_config WHERE id = 1")
    fun observeConfig(): Flow<AssistantConfigEntity?>

    @Query("SELECT * FROM assistant_config WHERE id = 1")
    suspend fun getConfig(): AssistantConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: AssistantConfigEntity)
}
