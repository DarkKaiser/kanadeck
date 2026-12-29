package com.darkkaiser.kanadeck.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darkkaiser.kanadeck.audio.JapaneseTtsManager
import com.darkkaiser.kanadeck.audio.TtsStatus
import com.darkkaiser.kanadeck.data.local.prefs.UserPreferencesRepository
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.ThemeMode
import com.darkkaiser.kanadeck.data.model.TtsSpeechRate
import com.darkkaiser.kanadeck.data.model.UserPreferences
import com.darkkaiser.kanadeck.data.repository.KanaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SettingsEvent {
    data object DataCleared : SettingsEvent
    data object TtsUnavailable : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val kanaRepository: KanaRepository,
    private val ttsManager: JapaneseTtsManager
) : ViewModel() {

    val ttsStatus: StateFlow<TtsStatus> = ttsManager.status

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    private val _events = MutableSharedFlow<SettingsEvent>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    fun setAlwaysShowReading(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAlwaysShowReading(enabled) }
    }

    fun setVibrateOnCardChange(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setVibrateOnCardChange(enabled) }
    }

    fun setAutoPlayTts(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoPlayTts(enabled) }
    }

    fun setFontStyle(style: KanaFontStyle) {
        viewModelScope.launch { preferencesRepository.setFontStyle(style) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setTtsSpeechRate(rate: TtsSpeechRate) {
        ttsManager.setSpeechRate(rate.rate)
        viewModelScope.launch { preferencesRepository.setTtsSpeechRate(rate) }
    }

    fun testTtsVoice() {
        val spoken = ttsManager.speak("あ、い、う")
        if (!spoken) {
            viewModelScope.launch { _events.emit(SettingsEvent.TtsUnavailable) }
        }
    }

    fun reinitializeTts() {
        ttsManager.forceReinitialize()
    }

    fun stopTts() {
        ttsManager.stop()
    }

    fun clearStudyStats() {
        viewModelScope.launch {
            kanaRepository.clearStudyStats()
            _events.emit(SettingsEvent.DataCleared)
        }
    }

    fun clearBookmarks() {
        viewModelScope.launch {
            kanaRepository.clearBookmarks()
            _events.emit(SettingsEvent.DataCleared)
        }
    }
}
