package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MemoryCategory(val labelTe: String, val labelEn: String) {
    USER_PREFERENCE("అభిరుచులు", "Preference"),
    LANGUAGE("భాష", "Language"),
    FREQUENT_COMMAND("ఆదేశాలు", "Command"),
    REMINDER("రిమైండర్లు", "Reminder"),
    CONFIGURATION("కాన్ఫిగ్", "Config")
}

@Entity(tableName = "conversation_messages")
data class ConversationMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model"
    val content: String,
    val languageTag: String = "te-IN",
    val timestamp: Long = System.currentTimeMillis(),
    val isSummary: Boolean = false
)

@Entity(tableName = "memory_records")
data class MemoryRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // MemoryCategory.name
    val title: String,
    val content: String,
    val isSensitive: Boolean = false,
    val approvedByUser: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "assistant_config")
data class AssistantConfigEntity(
    @PrimaryKey val id: Int = 1,
    val preferredLanguage: String = "te-IN", // "te-IN", "en-IN", "mix"
    val modelName: String = "gemini-4-hydrogen",
    val speechRate: Float = 0.95f,
    val speechPitch: Float = 1.0f,
    val autoSpeakEnabled: Boolean = true,
    val contextWindowSize: Int = 12,
    val updatedAt: Long = System.currentTimeMillis()
)
