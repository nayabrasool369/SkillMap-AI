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

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeUtteranceId = MutableStateFlow<String?>(null)
    val activeUtteranceId: StateFlow<String?> = _activeUtteranceId.asStateFlow()

    init {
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
            } else {
                Log.w("SkillBuddySpeaker", "TTS init failed with status=$status")
            }
        }
    }

    fun speak(text: String, language: MentorLanguage, utteranceTag: String = UUID.randomUUID().toString()) {
        val engine = tts ?: return
        if (!isInitialized) return
        val cleanText = text.replace(Regex("[*#`_]"), "").trim()
        if (cleanText.isBlank()) return

        if (_isSpeaking.value && _activeUtteranceId.value == utteranceTag) {
            stop()
            return
        }

        val desiredLocale = Locale.forLanguageTag(language.speechLocaleTag)
        val availability = engine.isLanguageAvailable(desiredLocale)
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = desiredLocale
        } else {
            val fallbackLocale = Locale.forLanguageTag("en-IN")
            if (engine.isLanguageAvailable(fallbackLocale) >= TextToSpeech.LANG_AVAILABLE) {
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
