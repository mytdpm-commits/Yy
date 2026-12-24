package com.example.ai

import android.util.Log
import com.example.data.local.ConversationMessageEntity
import com.example.data.local.MemoryRecordEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAssistantEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class SupportedGeminiModel(
    val id: String,
    val displayName: String,
    val subtitleTe: String,
    val thinkingLevel: ThinkingLevel
)

val SUPPORTED_GEMINI_MODELS = listOf(
    SupportedGeminiModel(
        id = "gemini-4-hydrogen",
        displayName = "Gemini 4 Hydrogen",
        subtitleTe = "ప్రధాన AI ఇంజిన్ • సమతుల్య వేగం మరియు మేధస్సు",
        thinkingLevel = ThinkingLevel.LOW
    ),
    SupportedGeminiModel(
        id = "gemini-3.5-flash-lite",
        displayName = "Gemini 3.5 Flash-Lite",
        subtitleTe = "అత్యంత వేగవంతమైన వాయిస్ ప్రతిస్పందన",
        thinkingLevel = ThinkingLevel.MINIMAL
    ),
    SupportedGeminiModel(
        id = "gemini-3.8-flash",
        displayName = "Gemini 3.8 Flash",
        subtitleTe = "లోతైన విశ్లేషణ మరియు వివరణాత్మక సమాధానాలు",
        thinkingLevel = ThinkingLevel.LOW
    )
)

sealed class GeminiStreamEvent {
    data class Chunk(val accumulatedText: String, val modelUsed: String) : GeminiStreamEvent()
    data class Completed(val fullText: String, val modelUsed: String) : GeminiStreamEvent()
}

class GeminiAssistantEngine {

    private fun buildSystemInstruction(
        preferredLanguage: String,
        approvedMemories: List<MemoryRecordEntity>
    ): Content {
        val languageDirective = when (preferredLanguage) {
            "en-IN" -> "Respond primarily in clear, polite English, addressing the user respectfully as Sir."
            "mix" -> "Respond naturally in Telugu-English mixed style (Tenglish / natural Telugu with clear English technical terms), addressing the user respectfully as సర్ or Sir."
            else -> "Respond primarily in natural, clear, respectful Telugu (తెలుగు), addressing the user as సర్. Understand Telugu, English, and Telugu-English mixed inputs effortlessly."
        }

        val memoryBlock = if (approvedMemories.isEmpty()) {
            "None saved yet."
        } else {
            approvedMemories
                .filter { !it.isSensitive }
                .take(15)
                .joinToString("\n") { "- [${it.category}] ${it.title}: ${it.content}" }
        }

        val prompt = """
            You are JARVIS (Just A Rather Very Intelligent System), an advanced personal AI assistant operating on an Android smartphone (Vivo X200 Pro).
            Personality & Rules:
            - Professional, calm, intelligent, futuristic, and highly responsive.
            - $languageDirective
            - Keep answers concise and direct for simple questions; provide structured, clear explanations for complex topics.
            - Avoid unnecessary markdown clutter when speaking naturally (minimal symbols).
            - Never claim a device action, Termux shell command, call, or external task was completed unless it truly executed inside this app.
            - Be honest about capabilities: you can answer questions, draft plans, translate, explain, remember user-approved preferences locally, and generate helpful Termux:API commands when asked.
            - Never ask for, reveal, repeat, or store passwords or API keys.

            User-approved local memory context (non-sensitive):
            $memoryBlock
        """.trimIndent()

        return content { text(prompt) }
    }

    private fun createModel(
        modelId: String,
        thinkingLevel: ThinkingLevel,
        systemInstruction: Content? = null
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    this.thinkingLevel = thinkingLevel
                }
                temperature = 0.65f
            },
            systemInstruction = systemInstruction
        )
    }

    private val summarizerModel by lazy {
        createModel(
            modelId = "gemini-3.5-flash-lite",
            thinkingLevel = ThinkingLevel.MINIMAL,
            systemInstruction = content {
                text("Summarize the conversation concisely in Telugu (2-4 bullet points or sentences) preserving key facts, preferences, and topics. Never include secrets or API keys.")
            }
        )
    }

    private fun resolvePrimaryModelInfo(requestedModelId: String): SupportedGeminiModel {
        return SUPPORTED_GEMINI_MODELS.firstOrNull { it.id == requestedModelId }
            ?: SUPPORTED_GEMINI_MODELS.first()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        primaryName: String,
        fallback: GenerativeModel,
        fallbackName: String,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        if (primaryName == fallbackName) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(primary, primaryName) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, primaryName) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $primaryName timed out; failing over to $fallbackName")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model $primaryName hit transient error; failing over to $fallbackName", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, fallbackName) }
    }

    suspend fun streamReply(
        userMessage: String,
        history: List<ConversationMessageEntity>,
        approvedMemories: List<MemoryRecordEntity>,
        preferredLanguage: String,
        requestedModelId: String,
        onChunk: (GeminiStreamEvent.Chunk) -> Unit
    ): GeminiStreamEvent.Completed {
        val sysInstruction = buildSystemInstruction(preferredLanguage, approvedMemories)
        val primaryInfo = resolvePrimaryModelInfo(requestedModelId)
        val fallbackInfo = SUPPORTED_GEMINI_MODELS.first { it.id == "gemini-3.5-flash-lite" }

        val primaryModel = createModel(primaryInfo.id, primaryInfo.thinkingLevel, sysInstruction)
        val fallbackModel = createModel(fallbackInfo.id, fallbackInfo.thinkingLevel, sysInstruction)

        val chatHistory = history.map { msg ->
            content(role = if (msg.role == "user") "user" else "model") {
                text(msg.content)
            }
        }

        val (fullText, modelUsed) = runWithFallback(
            primary = primaryModel,
            primaryName = primaryInfo.id,
            fallback = fallbackModel,
            fallbackName = fallbackInfo.id
        ) { model, modelName ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(GeminiStreamEvent.Chunk(buffer.toString(), modelName))
                }
            }
            buffer.toString() to modelName
        }

        return GeminiStreamEvent.Completed(fullText.trim(), modelUsed)
    }

    suspend fun summarizeMessages(messages: List<ConversationMessageEntity>): String {
        val transcript = messages.joinToString("\n") { msg ->
            val speaker = if (msg.role == "user") "User" else "JARVIS"
            "$speaker: ${msg.content}"
        }
        val prompt = "ఈ సంభాషణను తెలుగులో క్లుప్తంగా సంగ్రహించండి:\n$transcript"
        val buffer = StringBuilder()
        withTimeout(FALLBACK_TIMEOUT_MS) {
            summarizerModel.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
        }
        return buffer.toString().trim()
    }

    fun mapErrorToTeluguMessage(error: Throwable, isOnline: Boolean): String {
        if (!isOnline) {
            return "సర్, ప్రస్తుతం ఇంటర్నెట్ కనెక్షన్ అందుబాటులో లేదు."
        }
        val raw = error.message.orEmpty().lowercase()
        return when {
            error is TimeoutCancellationException || error is RequestTimeoutException ->
                "సర్, Gemini AI నుండి సమాధానం రావడానికి ఎక్కువ సమయం పట్టింది. మళ్లీ ప్రయత్నించండి."
            error is QuotaExceededException || "429" in raw || "quota" in raw || "rate limit" in raw ->
                "సర్, Gemini AI వినియోగ పరిమితి తాత్కాలికంగా మించిపోయింది. కొద్దిసేపు ఆగి మళ్లీ ప్రయత్నించండి."
            "app check" in raw || "403" in raw || "401" in raw ->
                "సర్, Gemini AI ధృవీకరణ సమస్య ఏర్పడింది. యాప్‌ను పునఃప్రారంభించి ప్రయత్నించండి."
            "network" in raw || "unable to resolve host" in raw || "timeout" in raw ->
                "సర్, ప్రస్తుతం ఇంటర్నెట్ కనెక్షన్ అందుబాటులో లేదు."
            else ->
                "సర్, Gemini AI సర్వర్‌తో కనెక్షన్ సమస్య ఏర్పడింది."
        }
    }
}
