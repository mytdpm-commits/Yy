package com.example.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MemoryRepository(private val dao: JarvisDao) {

    val messages: Flow<List<ConversationMessageEntity>> = dao.observeMessages()

    val memories: Flow<List<MemoryRecordEntity>> = dao.observeAllMemories()

    val config: Flow<AssistantConfigEntity> = dao.observeConfig().map { it ?: AssistantConfigEntity() }

    suspend fun ensureDefaultsSeeded() {
        if (dao.getConfig() == null) {
            dao.upsertConfig(AssistantConfigEntity())
        }
        if (dao.countMemories() == 0) {
            val now = System.currentTimeMillis()
            val defaultRecords = listOf(
                MemoryRecordEntity(
                    category = MemoryCategory.LANGUAGE.name,
                    title = "Default Language",
                    content = "Telugu (te-IN) — తెలుగు-ఇంగ్లీష్ మిశ్రమ ఆదేశాలకు మద్దతు",
                    timestamp = now
                ),
                MemoryRecordEntity(
                    category = MemoryCategory.FREQUENT_COMMAND.name,
                    title = "హాయ్ జార్విస్",
                    content = "జార్విస్‌ను పలకరించండి మరియు సిద్ధంగా ఉన్న స్థితిని తెలుసుకోండి",
                    timestamp = now - 1000
                ),
                MemoryRecordEntity(
                    category = MemoryCategory.FREQUENT_COMMAND.name,
                    title = "జార్విస్ విను",
                    content = "వాయిస్ ఇన్‌పుట్ కోసం మైక్రోఫోన్‌ను ప్రారంభించండి",
                    timestamp = now - 2000
                ),
                MemoryRecordEntity(
                    category = MemoryCategory.FREQUENT_COMMAND.name,
                    title = "జార్విస్ ఆపు",
                    content = "మాట్లాడటం లేదా ప్రతిస్పందనను వెంటనే ఆపండి",
                    timestamp = now - 3000
                ),
                MemoryRecordEntity(
                    category = MemoryCategory.FREQUENT_COMMAND.name,
                    title = "జార్విస్ మళ్లీ చెప్పు",
                    content = "చివరి సమాధానాన్ని మళ్లీ తెలుగులో వినండి",
                    timestamp = now - 4000
                ),
                MemoryRecordEntity(
                    category = MemoryCategory.FREQUENT_COMMAND.name,
                    title = "జార్విస్ సహాయం చేయి",
                    content = "అందుబాటులో ఉన్న వాయిస్ ఆదేశాలు మరియు సహాయం చూడండి",
                    timestamp = now - 5000
                )
            )
            defaultRecords.forEach { dao.insertMemory(it) }
        }
    }

    suspend fun saveMessage(
        role: String,
        content: String,
        languageTag: String = "te-IN",
        isSummary: Boolean = false
    ): Long {
        val sanitized = redactSecrets(content)
        return dao.insertMessage(
            ConversationMessageEntity(
                role = role,
                content = sanitized,
                languageTag = languageTag,
                isSummary = isSummary
            )
        )
    }

    suspend fun getRecentMessages(limit: Int): List<ConversationMessageEntity> {
        return dao.getRecentMessages(limit).reversed()
    }

    suspend fun deleteMessage(id: Long) = dao.deleteMessageById(id)

    suspend fun clearAllMessages() = dao.clearAllMessages()

    suspend fun replaceMessagesWithSummary(idsToRemove: List<Long>, summaryText: String) {
        if (idsToRemove.isNotEmpty()) {
            dao.deleteMessagesByIds(idsToRemove)
        }
        dao.insertMessage(
            ConversationMessageEntity(
                role = "model",
                content = redactSecrets(summaryText),
                isSummary = true,
                timestamp = System.currentTimeMillis() - 1000L
            )
        )
    }

    suspend fun addMemory(
        category: MemoryCategory,
        title: String,
        content: String,
        isSensitive: Boolean = false,
        approvedByUser: Boolean = true
    ): Long {
        return dao.insertMemory(
            MemoryRecordEntity(
                category = category.name,
                title = redactSecrets(title.trim()),
                content = redactSecrets(content.trim()),
                isSensitive = isSensitive,
                approvedByUser = approvedByUser
            )
        )
    }

    suspend fun updateMemory(record: MemoryRecordEntity) {
        dao.updateMemory(
            record.copy(
                title = redactSecrets(record.title.trim()),
                content = redactSecrets(record.content.trim()),
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMemory(id: Long) = dao.deleteMemoryById(id)

    suspend fun getApprovedMemories(): List<MemoryRecordEntity> = dao.getApprovedMemories()

    suspend fun getConfig(): AssistantConfigEntity = dao.getConfig() ?: AssistantConfigEntity()

    suspend fun updateConfig(config: AssistantConfigEntity) {
        dao.upsertConfig(config.copy(updatedAt = System.currentTimeMillis()))
    }

    fun containsPotentialSecret(text: String): Boolean {
        return SECRET_PATTERNS.any { it.containsMatchIn(text) }
    }

    /**
     * Prevents API keys, bearer tokens, or explicit passwords from ever entering SQLite memory.
     */
    fun redactSecrets(input: String): String {
        var result = input
        SECRET_PATTERNS.forEach { regex ->
            result = regex.replace(result, "[REDACTED_SECRET]")
        }
        return result
    }

    companion object {
        private val SECRET_PATTERNS = listOf(
            Regex("""AIza[0-9A-Za-z\-_]{20,}"""),
            Regex("""sk-[0-9A-Za-z\-_]{16,}"""),
            Regex("""(?i)\b(gemini_api_key|api[_\s-]?key|password|passwd|secret[_\s-]?key)\s*[:=]\s*\S+""")
        )
    }
}
