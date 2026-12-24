package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceEngine"

enum class BuiltInVoiceCommand {
    GREETING,
    LISTEN,
    STOP,
    REPEAT,
    HELP
}

object VoiceCommandParser {
    fun parse(rawInput: String): BuiltInVoiceCommand? {
        val normalized = rawInput.trim().lowercase()
        return when {
            normalized in listOf("జార్విస్ ఆపు", "ఆపు", "ఆపండి", "jarvis stop", "stop speaking", "stop") ->
                BuiltInVoiceCommand.STOP
            normalized in listOf("జార్విస్ మళ్లీ చెప్పు", "మళ్లీ చెప్పు", "repeat", "jarvis repeat", "say again") ->
                BuiltInVoiceCommand.REPEAT
            normalized in listOf("జార్విస్ సహాయం చేయి", "సహాయం", "సహాయం చేయి", "jarvis help", "help") ->
                BuiltInVoiceCommand.HELP
            normalized in listOf("జార్విస్ విను", "విను", "jarvis listen", "listen") ->
                BuiltInVoiceCommand.LISTEN
            normalized in listOf("హాయ్ జార్విస్", "హలో జార్విస్", "hi jarvis", "hey jarvis", "hello jarvis") ->
                BuiltInVoiceCommand.GREETING
            else -> null
        }
    }
}

object SpeechSanitizer {
    private val CODE_BLOCK_REGEX = Regex("```[\\s\\S]*?```")
    private val URL_REGEX = Regex("https?://\\S+")
    private val MARKDOWN_SYMBOLS_REGEX = Regex("[*_#`~>|]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    fun cleanForSpeech(text: String): String {
        return text
            .replace(CODE_BLOCK_REGEX, " కోడ్ బ్లాక్ స్క్రీన్‌పై ఉంది. ")
            .replace(URL_REGEX, "")
            .replace(MARKDOWN_SYMBOLS_REGEX, "")
            .replace(Regex("^\\s*[-•]\\s*", RegexOption.MULTILINE), "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }
}

class SpeechToTextEngine(
    private val context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onReadyChanged: (Boolean) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private var lastTranscript: String = ""
    private var lastTranscriptTimestamp: Long = 0L

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(preferredLanguage: String) {
        mainHandler.post {
            if (!isAvailable) {
                onError("సర్, ఈ పరికరంలో వాయిస్ రికగ్నిషన్ సేవ అందుబాటులో లేదు.")
                return@post
            }

            try {
                destroyInternal()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
                speechRecognizer = recognizer

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        onReadyChanged(true)
                    }

                    override fun onBeginningOfSpeech() {
                        _isListening.value = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _rmsLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _rmsLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        onReadyChanged(false)
                        if (error == SpeechRecognizer.ERROR_CLIENT) return
                        val message = when (error) {
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "సర్, వాయిస్ ఇన్‌పుట్ కోసం మైక్రోఫోన్ అనుమతి అవసరం."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "సర్, వాయిస్ గుర్తింపుకు ఇంటర్నెట్ కనెక్షన్ అందుబాటులో లేదు."
                            SpeechRecognizer.ERROR_AUDIO ->
                                "సర్, మైక్రోఫోన్ ఆడియోను స్వీకరించలేకపోయాను. మరోసారి ప్రయత్నించండి."
                            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "సర్, మీ వాయిస్‌ను స్పష్టంగా గుర్తించలేకపోయాను. మరోసారి ప్రయత్నించండి."
                            else ->
                                "సర్, వాయిస్ గుర్తింపులో తాత్కాలిక సమస్య ఏర్పడింది. మరోసారి ప్రయత్నించండి."
                        }
                        onError(message)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        onReadyChanged(false)
                        val text = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (text.isEmpty()) {
                            onError("సర్, మీ వాయిస్‌ను స్పష్టంగా గుర్తించలేకపోయాను. మరోసారి ప్రయత్నించండి.")
                            return
                        }
                        val now = System.currentTimeMillis()
                        if (text.equals(lastTranscript, ignoreCase = true) && now - lastTranscriptTimestamp < 1500L) {
                            return
                        }
                        lastTranscript = text
                        lastTranscriptTimestamp = now
                        onFinalResult(text)
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotEmpty()) {
                            onPartialResult(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val langTag = when (preferredLanguage) {
                    "en-IN" -> "en-IN"
                    else -> "te-IN"
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
                    putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
                }

                recognizer.startListening(intent)
                _isListening.value = true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                _isListening.value = false
                _rmsLevel.value = 0f
                onError("సర్, మైక్రోఫోన్‌ను ప్రారంభించలేకపోయాను. మరోసారి ప్రయత్నించండి.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            _isListening.value = false
            _rmsLevel.value = 0f
            onReadyChanged(false)
        }
    }

    fun destroy() {
        mainHandler.post { destroyInternal() }
    }

    private fun destroyInternal() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        _isListening.value = false
        _rmsLevel.value = 0f
    }
}

class TextToSpeechEngine(
    context: Context,
    private val onSpeakingStateChanged: (Boolean) -> Unit,
    private val onTtsError: (String) -> Unit
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var lastSpokenText: String = ""

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _teluguVoiceAvailable = MutableStateFlow(false)
    val teluguVoiceAvailable: StateFlow<Boolean> = _teluguVoiceAvailable.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val teluguLocale: Locale = Locale.Builder().setLanguage("te").setRegion("IN").build()
    private val indianEnglishLocale: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()

    private var speechRate: Float = 0.95f
    private var speechPitch: Float = 1.0f

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val teResult = engine.isLanguageAvailable(teluguLocale)
            val hasTelugu = teResult >= TextToSpeech.LANG_AVAILABLE
            _teluguVoiceAvailable.value = hasTelugu
            if (hasTelugu) {
                engine.language = teluguLocale
            } else {
                engine.language = indianEnglishLocale
                Log.w(TAG, "Telugu TTS pack not installed; falling back to en-IN locale")
            }
            engine.setSpeechRate(speechRate)
            engine.setPitch(speechPitch)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    onSpeakingStateChanged(true)
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    onSpeakingStateChanged(false)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    onSpeakingStateChanged(false)
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    _isSpeaking.value = false
                    onSpeakingStateChanged(false)
                }
            })
            _isReady.value = true
        } else {
            _isReady.value = false
            onTtsError("సర్, వాయిస్ అవుట్‌పుట్ (TTS) ఇంజిన్‌ను ప్రారంభించలేకపోయాను.")
        }
    }

    fun updateSettings(rate: Float, pitch: Float, preferredLanguage: String) {
        speechRate = rate.coerceIn(0.6f, 1.6f)
        speechPitch = pitch.coerceIn(0.7f, 1.4f)
        val engine = tts ?: return
        if (_isReady.value) {
            engine.setSpeechRate(speechRate)
            engine.setPitch(speechPitch)
            val targetLocale = when {
                preferredLanguage == "en-IN" -> indianEnglishLocale
                _teluguVoiceAvailable.value -> teluguLocale
                else -> indianEnglishLocale
            }
            runCatching { engine.language = targetLocale }
        }
    }

    fun speak(text: String, preferredLanguage: String = "te-IN") {
        val cleaned = SpeechSanitizer.cleanForSpeech(text)
        if (cleaned.isBlank()) return
        lastSpokenText = cleaned
        val engine = tts
        if (engine == null || !_isReady.value) {
            onTtsError("సర్, టెక్స్ట్-టు-స్పీచ్ ఇంజిన్ ఇంకా సిద్ధం కాలేదు.")
            return
        }
        updateSettings(speechRate, speechPitch, preferredLanguage)
        val utteranceId = UUID.randomUUID().toString()
        val result = engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.ERROR) {
            _isSpeaking.value = false
            onTtsError("సర్, సమాధానాన్ని వాయిస్‌లో చదవలేకపోయాను.")
        }
    }

    fun repeatLast(preferredLanguage: String = "te-IN"): Boolean {
        if (lastSpokenText.isBlank()) return false
        speak(lastSpokenText, preferredLanguage)
        return true
    }

    fun stop() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
        onSpeakingStateChanged(false)
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        _isReady.value = false
        _isSpeaking.value = false
    }
}
