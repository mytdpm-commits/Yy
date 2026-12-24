package com.example.ui.state

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiAssistantEngine
import com.example.data.local.AssistantConfigEntity
import com.example.data.local.JarvisDatabase
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryRecordEntity
import com.example.data.local.MemoryRepository
import com.example.util.NetworkMonitor
import com.example.voice.BuiltInVoiceCommand
import com.example.voice.SpeechToTextEngine
import com.example.voice.TextToSpeechEngine
import com.example.voice.VoiceCommandParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "JarvisViewModel"

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val database = JarvisDatabase.getInstance(application)
    private val memoryRepository = MemoryRepository(database.jarvisDao())
    private val geminiEngine = GeminiAssistantEngine()
    private val networkMonitor = NetworkMonitor(application)

    private var activeGenerationJob: Job? = null

    private val _uiState = MutableStateFlow(JarvisUiState())
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val dateFormatter = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())

    private val ttsEngine: TextToSpeechEngine = TextToSpeechEngine(
        context = application,
        onSpeakingStateChanged = { speaking ->
            _uiState.update { state ->
                val nextVisual = when {
                    speaking -> AssistantVisualState.SPEAKING
                    state.visualState == AssistantVisualState.SPEAKING -> AssistantVisualState.IDLE
                    else -> state.visualState
                }
                state.copy(isSpeaking = speaking, visualState = nextVisual)
            }
        },
        onTtsError = { message ->
            _uiState.update {
                it.copy(
                    statusBannerMessage = message,
                    visualState = AssistantVisualState.ERROR,
                    lastError = message
                )
            }
        }
    )

    private val sttEngine: SpeechToTextEngine = SpeechToTextEngine(
        context = application,
        onPartialResult = { partial ->
            _uiState.update { it.copy(liveTranscript = partial) }
        },
        onFinalResult = { finalTranscript ->
            _uiState.update { it.copy(liveTranscript = "") }
            handleUserInput(finalTranscript)
        },
        onError = { message ->
            _uiState.update {
                it.copy(
                    visualState = AssistantVisualState.ERROR,
                    lastError = message,
                    liveTranscript = ""
                )
            }
        },
        onReadyChanged = { ready ->
            _uiState.update { state ->
                val nextVisual = when {
                    ready -> AssistantVisualState.LISTENING
                    state.visualState == AssistantVisualState.LISTENING -> AssistantVisualState.IDLE
                    else -> state.visualState
                }
                state.copy(visualState = nextVisual)
            }
        }
    )

    init {
        _uiState.update { it.copy(sttAvailable = sttEngine.isAvailable) }
        startClockTicker()
        observeDataStreams()
        viewModelScope.launch {
            memoryRepository.ensureDefaultsSeeded()
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                val now = Date()
                _uiState.update {
                    it.copy(
                        clockTime = timeFormatter.format(now),
                        clockDate = dateFormatter.format(now).uppercase(Locale.getDefault())
                    )
                }
                delay(1000L)
            }
        }
    }

    private fun observeDataStreams() {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { state ->
                    val status = when {
                        !online -> ApiConnectionStatus.OFFLINE
                        state.apiStatus == ApiConnectionStatus.OFFLINE -> ApiConnectionStatus.READY
                        else -> state.apiStatus
                    }
                    state.copy(isOnline = online, apiStatus = status)
                }
            }
        }

        viewModelScope.launch {
            memoryRepository.messages.collect { messages ->
                _uiState.update { it.copy(messages = messages) }
            }
        }

        viewModelScope.launch {
            memoryRepository.memories.collect { memories ->
                _uiState.update { it.copy(memories = memories) }
            }
        }

        viewModelScope.launch {
            memoryRepository.config.collect { config ->
                ttsEngine.updateSettings(config.speechRate, config.speechPitch, config.preferredLanguage)
                _uiState.update {
                    it.copy(config = config, activeModelUsed = config.modelName)
                }
            }
        }

        viewModelScope.launch {
            ttsEngine.isReady.collect { ready ->
                _uiState.update { it.copy(ttsReady = ready) }
            }
        }

        viewModelScope.launch {
            ttsEngine.teluguVoiceAvailable.collect { available ->
                _uiState.update { it.copy(teluguTtsAvailable = available) }
            }
        }

        viewModelScope.launch {
            sttEngine.rmsLevel.collect { rms ->
                _uiState.update { it.copy(rmsLevel = rms) }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onMicPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(micPermissionDenied = !granted) }
        if (granted) {
            toggleListening()
        } else {
            val msg = "సర్, వాయిస్ ఇన్‌పుట్ కోసం మైక్రోఫోన్ అనుమతి అవసరం."
            _uiState.update { it.copy(lastError = msg, visualState = AssistantVisualState.ERROR) }
        }
    }

    fun toggleListening() {
        if (sttEngine.isListening.value) {
            sttEngine.stopListening()
            _uiState.update { it.copy(visualState = AssistantVisualState.IDLE, liveTranscript = "") }
            return
        }
        // Interrupt speaking cleanly before opening mic
        if (_uiState.value.isSpeaking) {
            ttsEngine.stop()
        }
        _uiState.update {
            it.copy(
                lastError = null,
                micPermissionDenied = false,
                visualState = AssistantVisualState.LISTENING,
                liveTranscript = ""
            )
        }
        sttEngine.startListening(_uiState.value.config.preferredLanguage)
    }

    fun stopAllActivity() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        sttEngine.stopListening()
        ttsEngine.stop()
        _uiState.update {
            it.copy(
                visualState = AssistantVisualState.IDLE,
                streamingReply = "",
                liveTranscript = "",
                statusBannerMessage = "సర్, ఆపేశాను."
            )
        }
    }

    fun repeatLastResponse() {
        val lang = _uiState.value.config.preferredLanguage
        val repeated = ttsEngine.repeatLast(lang)
        if (!repeated) {
            val lastAssistantMsg = _uiState.value.messages.lastOrNull { it.role == "model" }?.content
            if (!lastAssistantMsg.isNullOrBlank()) {
                ttsEngine.speak(lastAssistantMsg, lang)
            } else {
                _uiState.update { it.copy(statusBannerMessage = "సర్, మళ్లీ చెప్పడానికి ఇంకా సమాధానం లేదు.") }
            }
        }
    }

    fun speakMessage(text: String) {
        ttsEngine.speak(text, _uiState.value.config.preferredLanguage)
    }

    fun dismissError() {
        _uiState.update {
            it.copy(
                lastError = null,
                lastPromptForRetry = null,
                statusBannerMessage = null,
                visualState = AssistantVisualState.IDLE
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun retryLastPrompt() {
        val prompt = _uiState.value.lastPromptForRetry ?: return
        _uiState.update { it.copy(lastError = null, lastPromptForRetry = null) }
        sendToGemini(prompt, saveUserMessage = false)
    }

    fun handleUserInput(rawText: String) {
        val input = rawText.trim()
        if (input.isEmpty()) {
            val msg = "సర్, దయచేసి మీ ప్రశ్నను మాట్లాడండి లేదా టైప్ చేయండి."
            _uiState.update { it.copy(lastError = msg, visualState = AssistantVisualState.ERROR) }
            return
        }

        // Check for built-in Telugu/English voice commands first
        when (VoiceCommandParser.parse(input)) {
            BuiltInVoiceCommand.STOP -> {
                stopAllActivity()
                return
            }
            BuiltInVoiceCommand.REPEAT -> {
                repeatLastResponse()
                return
            }
            BuiltInVoiceCommand.LISTEN -> {
                toggleListening()
                return
            }
            BuiltInVoiceCommand.GREETING -> {
                val reply = "నమస్కారం సర్! నేను జార్విస్. మీకు ఏ విధంగా సహాయం చేయగలను?"
                viewModelScope.launch {
                    memoryRepository.saveMessage("user", input, _uiState.value.config.preferredLanguage)
                    memoryRepository.saveMessage("model", reply, _uiState.value.config.preferredLanguage)
                    if (_uiState.value.config.autoSpeakEnabled) {
                        ttsEngine.speak(reply, _uiState.value.config.preferredLanguage)
                    }
                }
                return
            }
            BuiltInVoiceCommand.HELP -> {
                val reply = buildString {
                    appendLine("సర్, మీరు ఈ వాయిస్ ఆదేశాలను ఉపయోగించవచ్చు:")
                    appendLine("• హాయ్ జార్విస్ — నన్ను పలకరించడానికి")
                    appendLine("• జార్విస్ విను — మైక్రోఫోన్ ప్రారంభించడానికి")
                    appendLine("• జార్విస్ ఆపు — మాట్లాడటం వెంటనే ఆపడానికి")
                    appendLine("• జార్విస్ మళ్లీ చెప్పు — చివరి సమాధానం వినడానికి")
                    appendLine("• గుర్తుంచుకో [విషయం] — మీ అనుమతితో మెమరీలో సేవ్ చేయడానికి")
                    append("ఏదైనా ప్రశ్న తెలుగు లేదా English లో అడగండి, సర్.")
                }
                viewModelScope.launch {
                    memoryRepository.saveMessage("user", input, _uiState.value.config.preferredLanguage)
                    memoryRepository.saveMessage("model", reply, _uiState.value.config.preferredLanguage)
                    if (_uiState.value.config.autoSpeakEnabled) {
                        ttsEngine.speak(reply, _uiState.value.config.preferredLanguage)
                    }
                }
                return
            }
            null -> Unit
        }

        // Detect explicit memory save requests & require user approval
        detectMemorySuggestion(input)?.let { prompt ->
            _uiState.update { it.copy(pendingMemoryPrompt = prompt) }
        }

        sendToGemini(input, saveUserMessage = true)
    }

    private fun detectMemorySuggestion(input: String): PendingMemoryPrompt? {
        val lower = input.lowercase()
        val prefixes = listOf(
            "గుర్తుంచుకో",
            "గుర్తుపెట్టుకో",
            "సేవ్ చేయి",
            "remember that",
            "remember my",
            "remember "
        )
        val matchedPrefix = prefixes.firstOrNull { lower.contains(it) } ?: return null
        if (memoryRepository.containsPotentialSecret(input)) {
            _uiState.update {
                it.copy(statusBannerMessage = "సర్, భద్రత కోసం పాస్‌వర్డ్‌లు లేదా API కీలను మెమరీలో సేవ్ చేయను.")
            }
            return null
        }
        val cleaned = input.substringAfter(matchedPrefix, missingDelimiterValue = input).trim()
        if (cleaned.length < 3) return null
        val category = when {
            lower.contains("రిమైండర్") || lower.contains("remind") -> MemoryCategory.REMINDER
            lower.contains("భాష") || lower.contains("language") -> MemoryCategory.LANGUAGE
            else -> MemoryCategory.USER_PREFERENCE
        }
        return PendingMemoryPrompt(
            title = cleaned.take(36),
            content = cleaned,
            category = category,
            isSensitive = false
        )
    }

    fun approvePendingMemory() {
        val pending = _uiState.value.pendingMemoryPrompt ?: return
        viewModelScope.launch {
            memoryRepository.addMemory(
                category = pending.category,
                title = pending.title,
                content = pending.content,
                isSensitive = pending.isSensitive,
                approvedByUser = true
            )
            _uiState.update {
                it.copy(
                    pendingMemoryPrompt = null,
                    statusBannerMessage = "సర్, ఈ విషయాన్ని స్థానిక మెమరీలో సేవ్ చేశాను."
                )
            }
        }
    }

    fun dismissPendingMemory() {
        _uiState.update { it.copy(pendingMemoryPrompt = null) }
    }

    private fun sendToGemini(input: String, saveUserMessage: Boolean) {
        if (!networkMonitor.checkCurrentConnectivity()) {
            val offlineMsg = "సర్, ప్రస్తుతం ఇంటర్నెట్ కనెక్షన్ అందుబాటులో లేదు."
            _uiState.update {
                it.copy(
                    visualState = AssistantVisualState.ERROR,
                    apiStatus = ApiConnectionStatus.OFFLINE,
                    lastError = offlineMsg,
                    lastPromptForRetry = input
                )
            }
            if (_uiState.value.config.autoSpeakEnabled) {
                ttsEngine.speak(offlineMsg, _uiState.value.config.preferredLanguage)
            }
            return
        }

        ttsEngine.stop()
        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            val config = memoryRepository.getConfig()
            val recentHistory = memoryRepository.getRecentMessages(config.contextWindowSize)
            val approvedMemories = memoryRepository.getApprovedMemories()

            if (saveUserMessage) {
                memoryRepository.saveMessage("user", input, config.preferredLanguage)
            }

            _uiState.update {
                it.copy(
                    visualState = AssistantVisualState.THINKING,
                    apiStatus = ApiConnectionStatus.ACTIVE,
                    streamingReply = "",
                    lastError = null,
                    lastPromptForRetry = null
                )
            }

            try {
                val result = geminiEngine.streamReply(
                    userMessage = input,
                    history = recentHistory,
                    approvedMemories = approvedMemories,
                    preferredLanguage = config.preferredLanguage,
                    requestedModelId = config.modelName,
                    onChunk = { chunk ->
                        _uiState.update {
                            it.copy(
                                streamingReply = chunk.accumulatedText,
                                activeModelUsed = chunk.modelUsed
                            )
                        }
                    }
                )

                val replyText = result.fullText
                if (replyText.isNotBlank()) {
                    memoryRepository.saveMessage("model", replyText, config.preferredLanguage)
                    _uiState.update {
                        it.copy(
                            streamingReply = "",
                            activeModelUsed = result.modelUsed,
                            apiStatus = ApiConnectionStatus.READY,
                            visualState = if (config.autoSpeakEnabled) AssistantVisualState.SPEAKING else AssistantVisualState.IDLE
                        )
                    }
                    if (config.autoSpeakEnabled) {
                        ttsEngine.speak(replyText, config.preferredLanguage)
                    }
                } else {
                    val emptyMsg = "సర్, Gemini AI నుండి ఖాళీ సమాధానం వచ్చింది. మరోసారి ప్రయత్నించండి."
                    _uiState.update {
                        it.copy(
                            streamingReply = "",
                            visualState = AssistantVisualState.ERROR,
                            apiStatus = ApiConnectionStatus.ERROR,
                            lastError = emptyMsg,
                            lastPromptForRetry = input
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini streaming failed", e)
                val teluguError = geminiEngine.mapErrorToTeluguMessage(
                    error = e,
                    isOnline = networkMonitor.checkCurrentConnectivity()
                )
                _uiState.update {
                    it.copy(
                        streamingReply = "",
                        visualState = AssistantVisualState.ERROR,
                        apiStatus = if (networkMonitor.checkCurrentConnectivity()) ApiConnectionStatus.ERROR else ApiConnectionStatus.OFFLINE,
                        lastError = teluguError,
                        lastPromptForRetry = input
                    )
                }
                if (config.autoSpeakEnabled) {
                    ttsEngine.speak(teluguError, config.preferredLanguage)
                }
            }
        }
    }

    // Memory CRUD
    fun filterMemoryCategory(category: MemoryCategory?) {
        _uiState.update { it.copy(selectedMemoryCategory = category) }
    }

    fun addMemory(category: MemoryCategory, title: String, content: String, isSensitive: Boolean) {
        if (title.isBlank() || content.isBlank()) return
        if (memoryRepository.containsPotentialSecret(title) || memoryRepository.containsPotentialSecret(content)) {
            _uiState.update {
                it.copy(statusBannerMessage = "సర్, పాస్‌వర్డ్‌లు లేదా API కీలను మెమరీలో సేవ్ చేయడం అనుమతించబడదు.")
            }
            return
        }
        viewModelScope.launch {
            memoryRepository.addMemory(category, title, content, isSensitive, approvedByUser = true)
            _uiState.update { it.copy(statusBannerMessage = "సర్, మెమరీ సేవ్ చేయబడింది.") }
        }
    }

    fun updateMemory(record: MemoryRecordEntity) {
        viewModelScope.launch {
            memoryRepository.updateMemory(record)
            _uiState.update { it.copy(statusBannerMessage = "సర్, మెమరీ అప్‌డేట్ చేయబడింది.") }
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            memoryRepository.deleteMemory(id)
        }
    }

    fun clearConversationHistory() {
        viewModelScope.launch {
            memoryRepository.clearAllMessages()
            _uiState.update { it.copy(statusBannerMessage = "సర్, సంభాషణ చరిత్ర తొలగించబడింది.") }
        }
    }

    fun summarizeOlderMessages() {
        val all = _uiState.value.messages
        if (all.size <= 4) {
            _uiState.update { it.copy(statusBannerMessage = "సర్, సంగ్రహించడానికి కనీసం 5 సందేశాలు ఉండాలి.") }
            return
        }
        if (!networkMonitor.checkCurrentConnectivity()) {
            _uiState.update { it.copy(statusBannerMessage = "సర్, సంగ్రహించడానికి ఇంటర్నెట్ కనెక్షన్ అవసరం.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSummarizing = true) }
            try {
                val older = all.dropLast(2)
                val summary = geminiEngine.summarizeMessages(older)
                if (summary.isNotBlank()) {
                    memoryRepository.replaceMessagesWithSummary(
                        idsToRemove = older.map { it.id },
                        summaryText = "సారాంశం:\n$summary"
                    )
                    _uiState.update {
                        it.copy(
                            isSummarizing = false,
                            statusBannerMessage = "సర్, పాత సంభాషణలు సంగ్రహించబడ్డాయి."
                        )
                    }
                } else {
                    _uiState.update { it.copy(isSummarizing = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to summarize conversation", e)
                _uiState.update {
                    it.copy(
                        isSummarizing = false,
                        statusBannerMessage = geminiEngine.mapErrorToTeluguMessage(e, networkMonitor.checkCurrentConnectivity())
                    )
                }
            }
        }
    }

    // Settings updates
    fun updateConfig(transform: (AssistantConfigEntity) -> AssistantConfigEntity) {
        viewModelScope.launch {
            val updated = transform(memoryRepository.getConfig())
            memoryRepository.updateConfig(updated)
        }
    }

    fun testTeluguVoice() {
        val lang = _uiState.value.config.preferredLanguage
        val sample = when (lang) {
            "en-IN" -> "Hello Sir. JARVIS voice engine is online and ready for your command."
            else -> "నమస్కారం సర్. నేను జార్విస్. తెలుగు వాయిస్ ఇంజిన్ సరిగ్గా పని చేస్తోంది."
        }
        ttsEngine.speak(sample, lang)
    }

    fun stopSpeaking() {
        ttsEngine.stop()
    }

    override fun onCleared() {
        super.onCleared()
        activeGenerationJob?.cancel()
        sttEngine.destroy()
        ttsEngine.shutdown()
        networkMonitor.unregister()
    }
}
