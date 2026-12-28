package com.darkkaiser.kanadeck.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class TtsStatus {
    INITIALIZING,
    READY,
    JAPANESE_NOT_SUPPORTED,
    ERROR
}

@Singleton
class JapaneseTtsManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val _status = MutableStateFlow(TtsStatus.INITIALIZING)
    val status: StateFlow<TtsStatus> = _status.asStateFlow()

    @Volatile
    private var tts: TextToSpeech? = null

    init {
        initialize()
    }

    private fun initialize() {
        runCatching {
            tts = TextToSpeech(context) { initStatus ->
                if (initStatus == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine == null) {
                        _status.value = TtsStatus.ERROR
                        return@TextToSpeech
                    }
                    val langResult = engine.setLanguage(Locale.JAPANESE)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                        langResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        _status.value = TtsStatus.JAPANESE_NOT_SUPPORTED
                    } else {
                        engine.setSpeechRate(0.92f)
                        _status.value = TtsStatus.READY
                    }
                } else {
                    _status.value = TtsStatus.ERROR
                }
            }
        }.onFailure {
            _status.value = TtsStatus.ERROR
        }
    }

    fun speak(text: String): Boolean {
        if (_status.value != TtsStatus.READY) return false
        val engine = tts ?: return false
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kanadeck_${System.nanoTime()}")
        return result == TextToSpeech.SUCCESS
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
