package com.darkkaiser.kanadeck.ui.common

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech

/**
 * 기기의 일본어 TTS 음성 데이터 설치 또는 TTS 설정 화면을 엽니다.
 */
fun openTtsSettings(context: Context) {
    val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
    val fallbackIntent = Intent("com.android.settings.TTS_SETTINGS")
    runCatching { context.startActivity(installIntent) }
        .onFailure { runCatching { context.startActivity(fallbackIntent) } }
}
