package com.example.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.MentorLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class SkillBuddySpeaker(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingSpeak: Triple<String, MentorLanguage, String>? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeUtteranceId = MutableStateFlow<String?>(null)
    val activeUtteranceId: StateFlow<String?> = _activeUtteranceId.asStateFlow()

    private fun ensureInitialized() {
        if (tts != null) return
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isInitialized = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                            _activeUtteranceId.value = utteranceId
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            _activeUtteranceId.value = null
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            _activeUtteranceId.value = null
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                            _activeUtteranceId.value = null
                        }
                    })
                    pendingSpeak?.let { (pendingText, pendingLang, pendingTag) ->
                        pendingSpeak = null
                        speakNow(pendingText, pendingLang, pendingTag)
                    }
                } else {
                    pendingSpeak = null
                    Log.w("SkillBuddySpeaker", "TTS init failed with status=$status")
                }
            }
        }.onFailure { error ->
            Log.w("SkillBuddySpeaker", "TTS creation failed: ${error.message}")
        }
    }

    fun speak(text: String, language: MentorLanguage, utteranceTag: String = UUID.randomUUID().toString()) {
        val cleanText = text.replace(Regex("[*#`_]"), "").trim()
        if (cleanText.isBlank()) return

        if (_isSpeaking.value && _activeUtteranceId.value == utteranceTag) {
            stop()
            return
        }

        if (!isInitialized) {
            pendingSpeak = Triple(cleanText, language, utteranceTag)
            ensureInitialized()
            return
        }
        speakNow(cleanText, language, utteranceTag)
    }

    private fun speakNow(cleanText: String, language: MentorLanguage, utteranceTag: String) {
        val engine = tts ?: return
        val desiredLocale = Locale.forLanguageTag(language.speechLocaleTag)
        val availability = runCatching { engine.isLanguageAvailable(desiredLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = desiredLocale
        } else {
            val fallbackLocale = Locale.forLanguageTag("en-IN")
            val fallbackAvail = runCatching { engine.isLanguageAvailable(fallbackLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (fallbackAvail >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = fallbackLocale
            } else {
                engine.language = Locale.US
            }
        }
        engine.setPitch(1.08f)
        engine.setSpeechRate(0.98f)
        _activeUtteranceId.value = utteranceTag
        _isSpeaking.value = true
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceTag)
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
        _activeUtteranceId.value = null
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        _isSpeaking.value = false
        _activeUtteranceId.value = null
    }
}
