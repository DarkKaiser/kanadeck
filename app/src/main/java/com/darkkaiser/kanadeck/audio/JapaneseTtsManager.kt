package com.darkkaiser.kanadeck.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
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
    @Volatile
    private var speechRate: Float = 0.92f
    private val initLock = Any()
    private val pendingUtterances = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    init {
        initialize()
    }

    private fun initialize() {
        synchronized(initLock) {
            _status.value = TtsStatus.INITIALIZING
            runCatching {
                val newEngine = TextToSpeech(context) { initStatus ->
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
                            engine.setSpeechRate(speechRate)
                            engine.setOnUtteranceProgressListener(
                                object : UtteranceProgressListener() {
                                    override fun onStart(utteranceId: String?) {}

                                    override fun onDone(utteranceId: String?) {
                                        completeUtterance(utteranceId)
                                    }

                                    @Deprecated("Deprecated in Java")
                                    override fun onError(utteranceId: String?) {
                                        completeUtterance(utteranceId)
                                    }

                                    override fun onError(utteranceId: String?, errorCode: Int) {
                                        completeUtterance(utteranceId)
                                    }
                                }
                            )
                            _status.value = TtsStatus.READY
                        }
                    } else {
                        _status.value = TtsStatus.ERROR
                    }
                }
                tts = newEngine
            }.onFailure {
                _status.value = TtsStatus.ERROR
            }
        }
    }

    /**
     * 시스템 설정에서 일본어 음성 데이터를 설치하고 돌아온 경우 TTS 엔진을 다시 초기화합니다.
     */
    fun reinitializeIfNeeded() {
        val currentStatus = _status.value
        if (currentStatus == TtsStatus.READY || currentStatus == TtsStatus.INITIALIZING) return
        synchronized(initLock) {
            val recheck = _status.value
            if (recheck == TtsStatus.READY || recheck == TtsStatus.INITIALIZING) return
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
        initialize()
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate
        tts?.setSpeechRate(rate)
    }

    fun speak(text: String): Boolean {
        return speakWithUtteranceId(text) != null
    }

    fun speakWithUtteranceId(text: String): String? {
        if (_status.value != TtsStatus.READY) return null
        val engine = tts ?: return null
        completeAllPendingUtterances()
        val utteranceId = "kanadeck_${System.nanoTime()}"
        val deferred = CompletableDeferred<Unit>()
        pendingUtterances[utteranceId] = deferred
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.SUCCESS) {
            return utteranceId
        }
        pendingUtterances.remove(utteranceId)?.complete(Unit)
        return null
    }

    suspend fun awaitUtteranceDone(utteranceId: String, timeoutMillis: Long = 1800L) {
        val deferred = pendingUtterances[utteranceId] ?: return
        try {
            withTimeoutOrNull(timeoutMillis) {
                deferred.await()
            }
        } finally {
            pendingUtterances.remove(utteranceId)
        }
    }

    private fun completeUtterance(utteranceId: String?) {
        if (utteranceId == null) return
        pendingUtterances.remove(utteranceId)?.complete(Unit)
    }

    private fun completeAllPendingUtterances() {
        val keys = pendingUtterances.keys.toList()
        for (key in keys) {
            pendingUtterances.remove(key)?.complete(Unit)
        }
    }

    fun stop() {
        completeAllPendingUtterances()
        tts?.stop()
    }

    fun shutdown() {
        completeAllPendingUtterances()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
