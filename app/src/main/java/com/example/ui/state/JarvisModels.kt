package com.example.ui.state

import com.example.data.local.AssistantConfigEntity
import com.example.data.local.ConversationMessageEntity
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryRecordEntity

enum class MainTab {
    HUD,
    MEMORY,
    SETTINGS
}

enum class AssistantVisualState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

enum class ApiConnectionStatus {
    READY,
    ACTIVE,
    OFFLINE,
    ERROR
}

data class PendingMemoryPrompt(
    val title: String,
    val content: String,
    val category: MemoryCategory = MemoryCategory.USER_PREFERENCE,
    val isSensitive: Boolean = false
)

data class JarvisUiState(
    val selectedTab: MainTab = MainTab.HUD,
    val visualState: AssistantVisualState = AssistantVisualState.IDLE,
    val apiStatus: ApiConnectionStatus = ApiConnectionStatus.READY,
    val isOnline: Boolean = true,
    val activeModelUsed: String = "gemini-4-hydrogen",
    val streamingReply: String = "",
    val liveTranscript: String = "",
    val lastError: String? = null,
    val lastPromptForRetry: String? = null,
    val micPermissionDenied: Boolean = false,
    val ttsReady: Boolean = false,
    val teluguTtsAvailable: Boolean = false,
    val sttAvailable: Boolean = false,
    val rmsLevel: Float = 0f,
    val isSpeaking: Boolean = false,
    val isSummarizing: Boolean = false,
    val clockTime: String = "--:--:--",
    val clockDate: String = "",
    val statusBannerMessage: String? = null,
    val pendingMemoryPrompt: PendingMemoryPrompt? = null,
    val messages: List<ConversationMessageEntity> = emptyList(),
    val memories: List<MemoryRecordEntity> = emptyList(),
    val config: AssistantConfigEntity = AssistantConfigEntity(),
    val selectedMemoryCategory: MemoryCategory? = null
)
