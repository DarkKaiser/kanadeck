package com.darkkaiser.kanadeck.data.local.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaRow
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.model.StudyFilter
import com.darkkaiser.kanadeck.data.model.ThemeMode
import com.darkkaiser.kanadeck.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    private object Keys {
        val INCLUDE_HIRAGANA = booleanPreferencesKey("include_hiragana")
        val INCLUDE_KATAKANA = booleanPreferencesKey("include_katakana")
        val INCLUDE_SEION = booleanPreferencesKey("include_seion")
        val INCLUDE_DAKUON_HANDAKUON = booleanPreferencesKey("include_dakuon_handakuon")
        val INCLUDE_YOON = booleanPreferencesKey("include_yoon")
        val SELECTED_ROWS = stringSetPreferencesKey("selected_rows")
        val REVIEW_FILTER_MODE = stringPreferencesKey("review_filter_mode")

        val ALWAYS_SHOW_READING = booleanPreferencesKey("always_show_reading")
        val VIBRATE_ON_CARD_CHANGE = booleanPreferencesKey("vibrate_on_card_change")
        val AUTO_PLAY_TTS = booleanPreferencesKey("auto_play_tts")
        val AUTO_ADVANCE_QUIZ_ON_CORRECT = booleanPreferencesKey("auto_advance_quiz_on_correct")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val savedRows = prefs[Keys.SELECTED_ROWS]
            val selectedRows = if (savedRows == null) {
                KanaRow.entries.toSet()
            } else {
                savedRows.mapNotNull { name ->
                    runCatching { KanaRow.valueOf(name) }.getOrNull()
                }.toSet()
            }

            val reviewMode = prefs[Keys.REVIEW_FILTER_MODE]
                ?.let { runCatching { ReviewFilterMode.valueOf(it) }.getOrNull() }
                ?: ReviewFilterMode.ALL

            val fontStyle = prefs[Keys.FONT_STYLE]
                ?.let { runCatching { KanaFontStyle.valueOf(it) }.getOrNull() }
                ?: KanaFontStyle.SERIF

            val themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM

            UserPreferences(
                studyFilter = StudyFilter(
                    includeHiragana = prefs[Keys.INCLUDE_HIRAGANA] ?: true,
                    includeKatakana = prefs[Keys.INCLUDE_KATAKANA] ?: true,
                    includeSeion = prefs[Keys.INCLUDE_SEION] ?: true,
                    includeDakuonHandakuon = prefs[Keys.INCLUDE_DAKUON_HANDAKUON] ?: true,
                    includeYoon = prefs[Keys.INCLUDE_YOON] ?: false,
                    selectedRows = selectedRows,
                    reviewFilterMode = reviewMode
                ),
                alwaysShowReading = prefs[Keys.ALWAYS_SHOW_READING] ?: false,
                vibrateOnCardChange = prefs[Keys.VIBRATE_ON_CARD_CHANGE] ?: true,
                autoPlayTts = prefs[Keys.AUTO_PLAY_TTS] ?: false,
                autoAdvanceQuizOnCorrect = prefs[Keys.AUTO_ADVANCE_QUIZ_ON_CORRECT] ?: false,
                fontStyle = fontStyle,
                themeMode = themeMode
            )
        }

    suspend fun updateStudyFilter(filter: StudyFilter) {
        dataStore.edit { prefs ->
            prefs[Keys.INCLUDE_HIRAGANA] = filter.includeHiragana
            prefs[Keys.INCLUDE_KATAKANA] = filter.includeKatakana
            prefs[Keys.INCLUDE_SEION] = filter.includeSeion
            prefs[Keys.INCLUDE_DAKUON_HANDAKUON] = filter.includeDakuonHandakuon
            prefs[Keys.INCLUDE_YOON] = filter.includeYoon
            prefs[Keys.SELECTED_ROWS] = filter.selectedRows.map { it.name }.toSet()
            prefs[Keys.REVIEW_FILTER_MODE] = filter.reviewFilterMode.name
        }
    }

    suspend fun resetStudyFilter() {
        updateStudyFilter(StudyFilter())
    }

    suspend fun setAlwaysShowReading(enabled: Boolean) {
        dataStore.edit { it[Keys.ALWAYS_SHOW_READING] = enabled }
    }

    suspend fun setVibrateOnCardChange(enabled: Boolean) {
        dataStore.edit { it[Keys.VIBRATE_ON_CARD_CHANGE] = enabled }
    }

    suspend fun setAutoPlayTts(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_PLAY_TTS] = enabled }
    }

    suspend fun setAutoAdvanceQuizOnCorrect(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_ADVANCE_QUIZ_ON_CORRECT] = enabled }
    }

    suspend fun setFontStyle(style: KanaFontStyle) {
        dataStore.edit { it[Keys.FONT_STYLE] = style.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }
}
