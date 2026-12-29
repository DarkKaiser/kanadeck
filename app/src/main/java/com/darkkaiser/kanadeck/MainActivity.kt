package com.darkkaiser.kanadeck

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.darkkaiser.kanadeck.audio.JapaneseTtsManager
import com.darkkaiser.kanadeck.data.local.prefs.UserPreferencesRepository
import com.darkkaiser.kanadeck.data.model.ThemeMode
import com.darkkaiser.kanadeck.data.model.TtsSpeechRate
import com.darkkaiser.kanadeck.ui.navigation.KanaDeckApp
import com.darkkaiser.kanadeck.ui.theme.KanaDeckTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = preferencesRepository.userPreferences
        .map { it.themeMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.SYSTEM
        )

    val ttsSpeechRate: StateFlow<TtsSpeechRate> = preferencesRepository.userPreferences
        .map { it.ttsSpeechRate }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TtsSpeechRate.NORMAL
        )
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var ttsManager: JapaneseTtsManager

    override fun onResume() {
        super.onResume()
        ttsManager.reinitializeIfNeeded()
    }

    override fun onStop() {
        super.onStop()
        ttsManager.stop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val ttsSpeechRate by mainViewModel.ttsSpeechRate.collectAsStateWithLifecycle()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(ttsSpeechRate) {
                ttsManager.setSpeechRate(ttsSpeechRate.rate)
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { isDark },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { isDark }
                )
                onDispose {}
            }

            KanaDeckTheme(themeMode = themeMode) {
                KanaDeckApp()
            }
        }
    }
}
