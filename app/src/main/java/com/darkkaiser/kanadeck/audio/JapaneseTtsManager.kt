package com.darkkaiser.kanadeck.audio

import android.content.Context
import android.os.SystemClock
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
import java.util.concurrent.Executors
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
    private val initExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "kanadeck-tts-init").apply { isDaemon = true }
    }
    @Volatile
    private var initGeneration: Long = 0L
    private var pendingInitStatus: Int? = null
    @Volatile
    private var lastInitAttemptElapsedMs: Long = 0L
    private val pendingUtterances = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    init {
        initExecutor.execute {
            synchronized(initLock) {
                initializeLocked()
            }
        }
    }

    private fun initializeLocked() {
        val generation = ++initGeneration
        pendingInitStatus = null
        lastInitAttemptElapsedMs = SystemClock.elapsedRealtime()
        _status.value = TtsStatus.INITIALIZING
        runCatching {
            val newEngine = TextToSpeech(context) { initStatus ->
                initExecutor.execute {
                    synchronized(initLock) {
                        if (generation != initGeneration) return@synchronized
                        val engine = tts
                        if (engine == null) {
                            // 생성자 반환 전 콜백이 먼저 호출된 경우 결과만 보류
                            pendingInitStatus = initStatus
                            return@synchronized
                        }
                        handleInitResultLocked(engine, initStatus, generation)
                    }
                }
            }
            tts = newEngine
            val deferredStatus = pendingInitStatus
            if (deferredStatus != null && generation == initGeneration) {
                pendingInitStatus = null
                initExecutor.execute {
                    synchronized(initLock) {
                        if (generation == initGeneration && tts === newEngine) {
                            handleInitResultLocked(newEngine, deferredStatus, generation)
                        }
                    }
                }
            }
        }.onFailure {
            tts = null
            pendingInitStatus = null
            _status.value = TtsStatus.ERROR
        }
    }

    companion object {
        private const val REINIT_COOLDOWN_MS = 5_000L

        @Volatile
        private var pendingReinitOnResume: Boolean = false

        fun markNeedsReinitializeOnResume() {
            pendingReinitOnResume = true
        }
    }

    private fun handleInitResultLocked(engine: TextToSpeech, initStatus: Int, generation: Long) {
        if (initStatus != TextToSpeech.SUCCESS) {
            releaseEngineLocked(engine)
            _status.value = TtsStatus.ERROR
            return
        }
        runCatching {
            val langResult = engine.setLanguage(Locale.JAPANESE)
            when {
                langResult == TextToSpeech.LANG_MISSING_DATA ||
                    langResult == TextToSpeech.LANG_NOT_SUPPORTED -> {
                    releaseEngineLocked(engine)
                    _status.value = TtsStatus.JAPANESE_NOT_SUPPORTED
                }
                langResult < TextToSpeech.LANG_AVAILABLE -> {
                    releaseEngineLocked(engine)
                    _status.value = TtsStatus.ERROR
                }
                else -> {
                    engine.setSpeechRate(speechRate)
                    engine.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {}

                            override fun onDone(utteranceId: String?) {
                                completeUtterance(utteranceId)
                            }

                            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                                completeUtterance(utteranceId)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                completeUtterance(utteranceId)
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                completeUtterance(utteranceId)
                                if (errorCode == TextToSpeech.ERROR_SERVICE ||
                                    errorCode == TextToSpeech.ERROR_NOT_INSTALLED_YET
                                ) {
                                    initExecutor.execute {
                                        synchronized(initLock) {
                                            if (generation == initGeneration && tts === engine) {
                                                _status.value = TtsStatus.ERROR
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    )
                    _status.value = TtsStatus.READY
                }
            }
        }.onFailure {
            releaseEngineLocked(engine)
            _status.value = TtsStatus.ERROR
        }
    }

    private fun releaseEngineLocked(engine: TextToSpeech) {
        runCatching { engine.stop() }
        runCatching { engine.shutdown() }
        if (tts === engine) {
            tts = null
        }
    }

    /**
     * 시스템 설정에서 일본어 음성 데이터를 설치하고 돌아온 경우나 일시적 오류 후 복귀 시
     * TTS 엔진을 다시 초기화합니다.
     */
    fun reinitializeIfNeeded() {
        val currentStatus = _status.value
        if (currentStatus == TtsStatus.READY || currentStatus == TtsStatus.INITIALIZING) {
            pendingReinitOnResume = false
            return
        }
        val elapsedSinceLastAttempt = SystemClock.elapsedRealtime() - lastInitAttemptElapsedMs
        if (!pendingReinitOnResume && elapsedSinceLastAttempt < REINIT_COOLDOWN_MS) {
            return
        }
        initExecutor.execute {
            synchronized(initLock) {
                reinitializeIfNeededLocked()
            }
        }
    }

    private fun reinitializeIfNeededLocked() {
        val recheck = _status.value
        if (recheck == TtsStatus.READY || recheck == TtsStatus.INITIALIZING) {
            pendingReinitOnResume = false
            return
        }
        val nowElapsed = SystemClock.elapsedRealtime()
        if (!pendingReinitOnResume && nowElapsed - lastInitAttemptElapsedMs < REINIT_COOLDOWN_MS) {
            return
        }
        pendingReinitOnResume = false
        tts?.let { releaseEngineLocked(it) }
        initializeLocked()
    }

    /**
     * 사용자가 수동으로 TTS 엔진 상태를 다시 확인할 때 즉시 재초기화합니다.
     */
    fun forceReinitialize() {
        if (_status.value == TtsStatus.INITIALIZING) return
        initExecutor.execute {
            synchronized(initLock) {
                if (_status.value == TtsStatus.INITIALIZING) return@synchronized
                pendingReinitOnResume = false
                tts?.let { releaseEngineLocked(it) }
                initializeLocked()
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate
        runCatching { tts?.setSpeechRate(rate) }
    }

    fun speak(text: String): Boolean {
        return speakInternal(text, trackCompletion = false) != null
    }

    fun speakWithUtteranceId(text: String): String? {
        return speakInternal(text, trackCompletion = true)
    }

    private fun speakInternal(text: String, trackCompletion: Boolean): String? {
        if (_status.value != TtsStatus.READY) return null
        val engine = tts ?: return null
        val generation = initGeneration
        completeAllPendingUtterances()
        val utteranceId = "kanadeck_${System.nanoTime()}"
        if (trackCompletion) {
            pendingUtterances[utteranceId] = CompletableDeferred()
        }
        val result = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)
        if (result == TextToSpeech.SUCCESS) {
            return utteranceId
        }
        if (trackCompletion) {
            pendingUtterances.remove(utteranceId)?.complete(Unit)
        }
        initExecutor.execute {
            synchronized(initLock) {
                if (generation == initGeneration && tts === engine) {
                    _status.value = TtsStatus.ERROR
                    reinitializeIfNeededLocked()
                }
            }
        }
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
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        completeAllPendingUtterances()
        initExecutor.execute {
            synchronized(initLock) {
                initGeneration++
                pendingInitStatus = null
                runCatching { tts?.stop() }
                runCatching { tts?.shutdown() }
                tts = null
            }
        }
    }
}
