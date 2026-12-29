package com.darkkaiser.kanadeck.data.local.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.darkkaiser.kanadeck.data.model.ChartDisplayMode
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaRow
import com.darkkaiser.kanadeck.data.model.QuizSource
import com.darkkaiser.kanadeck.data.model.QuizType
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.model.StudyFilter
import com.darkkaiser.kanadeck.data.model.ThemeMode
import com.darkkaiser.kanadeck.data.model.TtsSpeechRate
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
        val AUTO_PLAY_QUIZ_TTS = booleanPreferencesKey("auto_play_quiz_tts")
        val AUTO_ADVANCE_QUIZ_ON_CORRECT = booleanPreferencesKey("auto_advance_quiz_on_correct")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TTS_SPEECH_RATE = stringPreferencesKey("tts_speech_rate")
        val CHART_DISPLAY_MODE = stringPreferencesKey("chart_display_mode")
        val LAST_QUIZ_TYPE = stringPreferencesKey("last_quiz_type")
        val LAST_QUIZ_SOURCE = stringPreferencesKey("last_quiz_source")
        val LAST_QUIZ_QUESTION_COUNT = intPreferencesKey("last_quiz_question_count")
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

            val ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE]
                ?.let { runCatching { TtsSpeechRate.valueOf(it) }.getOrNull() }
                ?: TtsSpeechRate.NORMAL

            val chartDisplayMode = prefs[Keys.CHART_DISPLAY_MODE]
                ?.let { runCatching { ChartDisplayMode.valueOf(it) }.getOrNull() }
                ?: ChartDisplayMode.HIRAGANA

            val lastQuizType = prefs[Keys.LAST_QUIZ_TYPE]
                ?.let { runCatching { QuizType.valueOf(it) }.getOrNull() }
                ?: QuizType.KANA_TO_READING

            val lastQuizSource = prefs[Keys.LAST_QUIZ_SOURCE]
                ?.let { runCatching { QuizSource.valueOf(it) }.getOrNull() }
                ?: QuizSource.CURRENT_FILTER

            val lastQuizQuestionCount = when (val raw = prefs[Keys.LAST_QUIZ_QUESTION_COUNT]) {
                null -> 10
                0 -> null
                else -> raw.takeIf { it > 0 } ?: 10
            }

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
                autoPlayQuizTts = prefs[Keys.AUTO_PLAY_QUIZ_TTS] ?: false,
                autoAdvanceQuizOnCorrect = prefs[Keys.AUTO_ADVANCE_QUIZ_ON_CORRECT] ?: false,
                fontStyle = fontStyle,
                themeMode = themeMode,
                ttsSpeechRate = ttsSpeechRate,
                chartDisplayMode = chartDisplayMode,
                lastQuizType = lastQuizType,
                lastQuizSource = lastQuizSource,
                lastQuizQuestionCount = lastQuizQuestionCount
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

    suspend fun setAutoPlayQuizTts(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_PLAY_QUIZ_TTS] = enabled }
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

    suspend fun setTtsSpeechRate(rate: TtsSpeechRate) {
        dataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate.name }
    }

    suspend fun setChartDisplayMode(mode: ChartDisplayMode) {
        dataStore.edit { it[Keys.CHART_DISPLAY_MODE] = mode.name }
    }

    suspend fun setLastQuizType(type: QuizType) {
        dataStore.edit { it[Keys.LAST_QUIZ_TYPE] = type.name }
    }

    suspend fun setLastQuizSource(source: QuizSource) {
        dataStore.edit { it[Keys.LAST_QUIZ_SOURCE] = source.name }
    }

    suspend fun setLastQuizQuestionCount(count: Int?) {
        dataStore.edit { it[Keys.LAST_QUIZ_QUESTION_COUNT] = count ?: 0 }
    }

    suspend fun setReviewFilterMode(mode: ReviewFilterMode) {
        dataStore.edit { it[Keys.REVIEW_FILTER_MODE] = mode.name }
    }
}
