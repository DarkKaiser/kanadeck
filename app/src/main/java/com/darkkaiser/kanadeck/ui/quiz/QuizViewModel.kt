package com.darkkaiser.kanadeck.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darkkaiser.kanadeck.audio.JapaneseTtsManager
import com.darkkaiser.kanadeck.audio.TtsStatus
import com.darkkaiser.kanadeck.data.local.prefs.UserPreferencesRepository
import com.darkkaiser.kanadeck.data.model.KanaCharacter
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaProgress
import com.darkkaiser.kanadeck.data.model.QuizSource
import com.darkkaiser.kanadeck.data.model.QuizType
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.model.StudyFilter
import com.darkkaiser.kanadeck.data.model.UserPreferences
import com.darkkaiser.kanadeck.data.repository.KanaRepository
import com.darkkaiser.kanadeck.domain.FlashcardDeckGenerator
import com.darkkaiser.kanadeck.domain.QuizGenerator
import com.darkkaiser.kanadeck.domain.QuizQuestion
import com.darkkaiser.kanadeck.util.HapticFeedbackHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface QuizEvent {
    data object TtsUnavailable : QuizEvent
}

enum class QuizPhase {
    SETUP,
    IN_PROGRESS,
    RESULT
}

data class QuizUiState(
    val isLoaded: Boolean = false,
    val phase: QuizPhase = QuizPhase.SETUP,
    val selectedQuizType: QuizType = QuizType.KANA_TO_READING,
    val selectedSource: QuizSource = QuizSource.CURRENT_FILTER,
    val selectedQuestionCount: Int? = 10,
    val studyFilter: StudyFilter = StudyFilter(),
    val currentFilterCount: Int = 0,
    val weakCount: Int = 0,
    val bookmarkedCount: Int = 0,
    val ttsStatus: TtsStatus = TtsStatus.INITIALIZING,
    val fontStyle: KanaFontStyle = KanaFontStyle.SERIF,
    val vibrateEnabled: Boolean = true,
    val autoPlayQuizTts: Boolean = false,
    val autoAdvanceOnCorrect: Boolean = false,
    val questions: List<QuizQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val correctAnswersCount: Int = 0,
    val missedCharacters: List<KanaCharacter> = emptyList(),
    val progressMap: Map<Int, KanaProgress> = emptyMap()
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentQuestionIndex)

    val isLastQuestion: Boolean
        get() = questions.isNotEmpty() && currentQuestionIndex == questions.lastIndex

    val scriptMultiplier: Int
        get() = studyFilter.enabledScripts().size.coerceAtLeast(1)

    val selectedPoolCount: Int
        get() = when (selectedSource) {
            QuizSource.CURRENT_FILTER -> currentFilterCount
            QuizSource.WEAK_ONLY -> weakCount
            QuizSource.BOOKMARKED_ONLY -> bookmarkedCount
        }

    val selectedPoolQuestionCount: Int
        get() = selectedPoolCount * scriptMultiplier

    val effectiveQuestionCount: Int
        get() {
            val pool = selectedPoolQuestionCount
            val desired = selectedQuestionCount
            return if (desired != null && desired > 0) pool.coerceAtMost(desired) else pool
        }

    val canStartQuiz: Boolean
        get() = selectedPoolCount > 0 &&
            (selectedQuizType != QuizType.LISTENING_TO_KANA || ttsStatus == TtsStatus.READY)

    val accuracyPercent: Int
        get() = if (questions.isEmpty()) 0 else ((correctAnswersCount * 100f) / questions.size).toInt()
}

@HiltViewModel
class QuizViewModel @Inject constructor(
    private val kanaRepository: KanaRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val deckGenerator: FlashcardDeckGenerator,
    private val quizGenerator: QuizGenerator,
    private val ttsManager: JapaneseTtsManager,
    private val hapticFeedbackHelper: HapticFeedbackHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<QuizEvent>()
    val events: SharedFlow<QuizEvent> = _events.asSharedFlow()

    private var latestAllItems: List<KanaItemWithProgress> = emptyList()
    private var latestStudyFilter: StudyFilter = StudyFilter()
    private var latestPreferences: UserPreferences = UserPreferences()
    private var autoAdvanceJob: Job? = null
    private var hasRestoredQuizPrefs: Boolean = false

    init {
        viewModelScope.launch {
            combine(
                kanaRepository.observeAllKanaWithProgress(),
                preferencesRepository.userPreferences,
                ttsManager.status
            ) { allItems, prefs, ttsStatus ->
                Triple(allItems, prefs, ttsStatus)
            }.collect { (allItems, prefs, ttsStatus) ->
                latestAllItems = allItems
                latestStudyFilter = prefs.studyFilter
                latestPreferences = prefs

                val currentFilterCount = quizGenerator.resolveCandidateItems(
                    allItems = allItems,
                    studyFilter = prefs.studyFilter,
                    source = QuizSource.CURRENT_FILTER
                ).size
                val weakCount = allItems.count { it.progress.needsReview }
                val bookmarkedCount = allItems.count { it.progress.isBookmarked }
                val progressMap = allItems.associate { it.character.id to it.progress }

                val shouldRestore = !hasRestoredQuizPrefs
                hasRestoredQuizPrefs = true

                _uiState.update { state ->
                    val syncWithPrefs = shouldRestore || state.phase == QuizPhase.SETUP
                    state.copy(
                        isLoaded = true,
                        selectedQuizType = if (syncWithPrefs) prefs.lastQuizType else state.selectedQuizType,
                        selectedSource = if (syncWithPrefs) prefs.lastQuizSource else state.selectedSource,
                        selectedQuestionCount = if (syncWithPrefs) prefs.lastQuizQuestionCount else state.selectedQuestionCount,
                        studyFilter = prefs.studyFilter,
                        currentFilterCount = currentFilterCount,
                        weakCount = weakCount,
                        bookmarkedCount = bookmarkedCount,
                        ttsStatus = ttsStatus,
                        fontStyle = prefs.fontStyle,
                        vibrateEnabled = prefs.vibrateOnCardChange,
                        autoPlayQuizTts = prefs.autoPlayQuizTts,
                        autoAdvanceOnCorrect = prefs.autoAdvanceQuizOnCorrect,
                        progressMap = progressMap
                    )
                }
            }
        }
    }

    fun selectQuizType(type: QuizType) {
        _uiState.update { it.copy(selectedQuizType = type) }
        viewModelScope.launch {
            preferencesRepository.setLastQuizType(type)
        }
    }

    fun selectSource(source: QuizSource) {
        _uiState.update { it.copy(selectedSource = source) }
        viewModelScope.launch {
            preferencesRepository.setLastQuizSource(source)
        }
    }

    fun selectQuestionCount(count: Int?) {
        _uiState.update { it.copy(selectedQuestionCount = count) }
        viewModelScope.launch {
            preferencesRepository.setLastQuizQuestionCount(count)
        }
    }

    fun setAutoPlayQuizTts(enabled: Boolean) {
        if (!enabled) {
            ttsManager.stop()
        }
        viewModelScope.launch {
            preferencesRepository.setAutoPlayQuizTts(enabled)
            if (enabled) {
                val status = ttsManager.status.value
                if (status != TtsStatus.READY && status != TtsStatus.INITIALIZING) {
                    _events.emit(QuizEvent.TtsUnavailable)
                }
            }
        }
    }

    fun setAutoAdvanceOnCorrect(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoAdvanceQuizOnCorrect(enabled)
        }
    }

    fun updateStudyFilter(filter: StudyFilter) {
        viewModelScope.launch {
            preferencesRepository.updateStudyFilter(
                filter.copy(reviewFilterMode = latestStudyFilter.reviewFilterMode)
            )
        }
    }

    fun countCardsForFilter(filter: StudyFilter): Int {
        val scriptsCount = filter.enabledScripts().size
        if (scriptsCount == 0) return 0
        val candidateCount = when (_uiState.value.selectedSource) {
            QuizSource.CURRENT_FILTER -> deckGenerator.filterCharacters(
                latestAllItems,
                filter.copy(reviewFilterMode = ReviewFilterMode.ALL)
            ).size
            QuizSource.WEAK_ONLY -> latestAllItems.count { it.progress.needsReview }
            QuizSource.BOOKMARKED_ONLY -> latestAllItems.count { it.progress.isBookmarked }
        }
        return candidateCount * scriptsCount
    }

    fun startQuiz(customCharacterIds: Set<Int>? = null) {
        autoAdvanceJob?.cancel()
        val state = _uiState.value
        if (customCharacterIds == null && !state.canStartQuiz) return
        if (state.selectedQuizType == QuizType.LISTENING_TO_KANA && state.ttsStatus != TtsStatus.READY) return

        val questions = quizGenerator.generateQuiz(
            allItems = latestAllItems,
            studyFilter = latestStudyFilter,
            source = state.selectedSource,
            quizType = state.selectedQuizType,
            questionCount = if (customCharacterIds != null) null else state.selectedQuestionCount,
            customCharacterIds = customCharacterIds
        )
        if (questions.isEmpty()) return

        _uiState.update {
            it.copy(
                phase = QuizPhase.IN_PROGRESS,
                questions = questions,
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                correctAnswersCount = 0,
                missedCharacters = emptyList()
            )
        }

        if (state.selectedQuizType == QuizType.LISTENING_TO_KANA) {
            ttsManager.speak(questions.first().target.hiragana)
        }
    }

    fun selectOption(optionIndex: Int) {
        val state = _uiState.value
        if (state.phase != QuizPhase.IN_PROGRESS || state.selectedOptionIndex != null) return
        val question = state.currentQuestion ?: return
        val option = question.options.getOrNull(optionIndex) ?: return

        if (state.vibrateEnabled) {
            hapticFeedbackHelper.performCardTick()
        }

        val updatedMissed = if (!option.isCorrect && state.missedCharacters.none { it.id == question.target.id }) {
            state.missedCharacters + question.target
        } else {
            state.missedCharacters
        }

        _uiState.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                correctAnswersCount = if (option.isCorrect) it.correctAnswersCount + 1 else it.correctAnswersCount,
                missedCharacters = updatedMissed
            )
        }

        val spokenUtteranceId = if (question.quizType != QuizType.LISTENING_TO_KANA && state.autoPlayQuizTts) {
            ttsManager.speakWithUtteranceId(question.target.hiragana)
        } else {
            null
        }

        viewModelScope.launch {
            kanaRepository.recordQuizAnswer(
                characterId = question.target.id,
                isCorrect = option.isCorrect
            )
        }

        if (option.isCorrect && state.autoAdvanceOnCorrect) {
            autoAdvanceJob?.cancel()
            autoAdvanceJob = viewModelScope.launch {
                val minDelayJob = launch { delay(700L) }
                if (spokenUtteranceId != null) {
                    ttsManager.awaitUtteranceDone(spokenUtteranceId, timeoutMillis = 1800L)
                }
                minDelayJob.join()
                nextQuestion()
            }
        }
    }

    fun nextQuestion() {
        autoAdvanceJob?.cancel()
        ttsManager.stop()
        val state = _uiState.value
        if (state.phase != QuizPhase.IN_PROGRESS) return

        if (state.isLastQuestion) {
            _uiState.update { it.copy(phase = QuizPhase.RESULT) }
        } else {
            val nextIdx = state.currentQuestionIndex + 1
            _uiState.update {
                it.copy(
                    currentQuestionIndex = nextIdx,
                    selectedOptionIndex = null
                )
            }
            val nextQuestion = state.questions.getOrNull(nextIdx)
            if (nextQuestion != null && nextQuestion.quizType == QuizType.LISTENING_TO_KANA) {
                ttsManager.speak(nextQuestion.target.hiragana)
            }
        }
    }

    fun speakCurrentQuestion() {
        autoAdvanceJob?.cancel()
        val question = _uiState.value.currentQuestion ?: return
        val spoken = ttsManager.speak(question.target.hiragana)
        if (!spoken) {
            viewModelScope.launch { _events.emit(QuizEvent.TtsUnavailable) }
        }
    }

    fun speakCharacter(character: KanaCharacter) {
        val spoken = ttsManager.speak(character.hiragana)
        if (!spoken) {
            viewModelScope.launch { _events.emit(QuizEvent.TtsUnavailable) }
        }
    }

    fun toggleBookmark(characterId: Int) {
        autoAdvanceJob?.cancel()
        viewModelScope.launch {
            kanaRepository.toggleBookmark(characterId)
        }
    }

    fun retryMissedCharacters() {
        val missedIds = _uiState.value.missedCharacters.map { it.id }.toSet()
        if (missedIds.isEmpty()) return
        startQuiz(customCharacterIds = missedIds)
    }

    fun prepareWeakFlashcardReview(onReady: () -> Unit) {
        viewModelScope.launch {
            preferencesRepository.setReviewFilterMode(ReviewFilterMode.WEAK)
            onReady()
        }
    }

    fun cancelAutoAdvance() {
        autoAdvanceJob?.cancel()
    }

    fun stopTts() {
        ttsManager.stop()
    }

    fun resetToSetup() {
        autoAdvanceJob?.cancel()
        ttsManager.stop()
        _uiState.update {
            it.copy(
                phase = QuizPhase.SETUP,
                selectedQuizType = latestPreferences.lastQuizType,
                selectedSource = latestPreferences.lastQuizSource,
                selectedQuestionCount = latestPreferences.lastQuizQuestionCount,
                questions = emptyList(),
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                correctAnswersCount = 0,
                missedCharacters = emptyList()
            )
        }
    }
}
