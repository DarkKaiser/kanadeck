package com.darkkaiser.kanadeck.ui.quiz

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darkkaiser.kanadeck.audio.JapaneseTtsManager
import com.darkkaiser.kanadeck.audio.TtsStatus
import com.darkkaiser.kanadeck.data.catalog.KanaCatalog
import com.darkkaiser.kanadeck.data.local.prefs.UserPreferencesRepository
import com.darkkaiser.kanadeck.data.model.KanaCharacter
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaProgress
import com.darkkaiser.kanadeck.data.model.KanaScript
import com.darkkaiser.kanadeck.data.model.QuizSource
import com.darkkaiser.kanadeck.data.model.QuizType
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.model.StudyFilter
import com.darkkaiser.kanadeck.data.model.UserPreferences
import com.darkkaiser.kanadeck.data.repository.KanaRepository
import com.darkkaiser.kanadeck.domain.FlashcardDeckGenerator
import com.darkkaiser.kanadeck.domain.QuizGenerator
import com.darkkaiser.kanadeck.domain.QuizOption
import com.darkkaiser.kanadeck.domain.QuizQuestion
import com.darkkaiser.kanadeck.domain.QuizTarget
import com.darkkaiser.kanadeck.util.HapticFeedbackHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface QuizEvent {
    data object TtsUnavailable : QuizEvent
    data object NavigateToFlashcard : QuizEvent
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
    val missedTargets: List<QuizTarget> = emptyList(),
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
    private val savedStateHandle: SavedStateHandle,
    private val kanaRepository: KanaRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val deckGenerator: FlashcardDeckGenerator,
    private val quizGenerator: QuizGenerator,
    private val ttsManager: JapaneseTtsManager,
    private val hapticFeedbackHelper: HapticFeedbackHelper
) : ViewModel() {

    private companion object {
        const val KEY_PHASE = "quiz_phase"
        const val KEY_QUIZ_TYPE = "quiz_type"
        const val KEY_SOURCE = "quiz_source"
        const val KEY_QUESTION_COUNT = "quiz_question_count"
        const val KEY_CURRENT_INDEX = "quiz_current_index"
        const val KEY_SELECTED_OPTION_INDEX = "quiz_selected_option_index"
        const val KEY_CORRECT_COUNT = "quiz_correct_count"
        const val KEY_MISSED_TARGETS = "quiz_missed_targets"
        const val KEY_QUESTIONS = "quiz_questions"
    }

    private val _uiState = MutableStateFlow(restoreInitialState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private val _events = Channel<QuizEvent>(Channel.BUFFERED)
    val events: Flow<QuizEvent> = _events.receiveAsFlow()

    private var latestAllItems: List<KanaItemWithProgress> = emptyList()
    private var latestStudyFilter: StudyFilter = StudyFilter()
    private var latestPreferences: UserPreferences = UserPreferences()
    private var autoAdvanceJob: Job? = null
    private var navigationJob: Job? = null
    private var hasRestoredQuizPrefs: Boolean = _uiState.value.phase != QuizPhase.SETUP

    private fun restoreInitialState(): QuizUiState {
        val phase = savedStateHandle.get<String>(KEY_PHASE)
            ?.let { runCatching { QuizPhase.valueOf(it) }.getOrNull() }
            ?: QuizPhase.SETUP
        if (phase == QuizPhase.SETUP) return QuizUiState()

        val restoredQuestions = savedStateHandle.get<ArrayList<String>>(KEY_QUESTIONS)
            ?.mapNotNull { deserializeQuestion(it) }
            .orEmpty()
        if (restoredQuestions.isEmpty()) return QuizUiState()

        val quizType = savedStateHandle.get<String>(KEY_QUIZ_TYPE)
            ?.let { runCatching { QuizType.valueOf(it) }.getOrNull() }
            ?: QuizType.KANA_TO_READING
        val source = savedStateHandle.get<String>(KEY_SOURCE)
            ?.let { runCatching { QuizSource.valueOf(it) }.getOrNull() }
            ?: QuizSource.CURRENT_FILTER
        val rawQuestionCount = savedStateHandle.get<Int>(KEY_QUESTION_COUNT)
        val questionCount = if (rawQuestionCount == null || rawQuestionCount < 0) null else rawQuestionCount
        val currentIdx = (savedStateHandle.get<Int>(KEY_CURRENT_INDEX) ?: 0)
            .coerceIn(0, restoredQuestions.lastIndex)
        val rawSelected = savedStateHandle.get<Int>(KEY_SELECTED_OPTION_INDEX)
        val selectedOptionIndex = rawSelected?.takeIf { it >= 0 }
        val correctCount = savedStateHandle.get<Int>(KEY_CORRECT_COUNT) ?: 0
        val missedTargets = savedStateHandle.get<ArrayList<String>>(KEY_MISSED_TARGETS)
            ?.mapNotNull { deserializeTarget(it) }
            .orEmpty()

        return QuizUiState(
            phase = phase,
            selectedQuizType = quizType,
            selectedSource = source,
            selectedQuestionCount = questionCount,
            questions = restoredQuestions,
            currentQuestionIndex = currentIdx,
            selectedOptionIndex = selectedOptionIndex,
            correctAnswersCount = correctCount,
            missedTargets = missedTargets
        )
    }

    private fun persistQuizState(state: QuizUiState) {
        savedStateHandle[KEY_PHASE] = state.phase.name
        savedStateHandle[KEY_QUIZ_TYPE] = state.selectedQuizType.name
        savedStateHandle[KEY_SOURCE] = state.selectedSource.name
        savedStateHandle[KEY_QUESTION_COUNT] = state.selectedQuestionCount ?: -1
        savedStateHandle[KEY_CURRENT_INDEX] = state.currentQuestionIndex
        savedStateHandle[KEY_SELECTED_OPTION_INDEX] = state.selectedOptionIndex ?: -1
        savedStateHandle[KEY_CORRECT_COUNT] = state.correctAnswersCount
        savedStateHandle[KEY_MISSED_TARGETS] = ArrayList(
            state.missedTargets.map { "${it.character.id}:${it.script.name}" }
        )
        savedStateHandle[KEY_QUESTIONS] = if (state.phase == QuizPhase.SETUP) {
            null
        } else {
            ArrayList(state.questions.map { serializeQuestion(it) })
        }
    }

    private fun deserializeTarget(raw: String): QuizTarget? {
        val parts = raw.split(":")
        if (parts.size != 2) return null
        val character = parts[0].toIntOrNull()?.let { KanaCatalog.findById(it) } ?: return null
        val script = runCatching { KanaScript.valueOf(parts[1]) }.getOrNull() ?: return null
        return QuizTarget(character = character, script = script)
    }

    private fun serializeQuestion(question: QuizQuestion): String {
        val optionsPart = question.options.joinToString(",") { opt ->
            "${opt.character.id}:${opt.script.name}:${if (opt.isCorrect) 1 else 0}"
        }
        return "${question.index}|${question.target.id}|${question.script.name}|${question.quizType.name}|$optionsPart"
    }

    private fun deserializeQuestion(raw: String): QuizQuestion? {
        val parts = raw.split("|")
        if (parts.size != 5) return null
        val index = parts[0].toIntOrNull() ?: return null
        val target = parts[1].toIntOrNull()?.let { KanaCatalog.findById(it) } ?: return null
        val script = runCatching { KanaScript.valueOf(parts[2]) }.getOrNull() ?: return null
        val quizType = runCatching { QuizType.valueOf(parts[3]) }.getOrNull() ?: return null
        val options = parts[4].split(",").mapNotNull { token ->
            val fields = token.split(":")
            if (fields.size != 3) return@mapNotNull null
            val character = fields[0].toIntOrNull()?.let { KanaCatalog.findById(it) } ?: return@mapNotNull null
            val optScript = runCatching { KanaScript.valueOf(fields[1]) }.getOrNull() ?: return@mapNotNull null
            val isCorrect = fields[2] == "1"
            QuizOption(character = character, script = optScript, isCorrect = isCorrect)
        }
        if (options.isEmpty()) return null
        return QuizQuestion(
            index = index,
            target = target,
            script = script,
            quizType = quizType,
            options = options
        )
    }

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
        viewModelScope.launch {
            preferencesRepository.setLastQuizType(type)
        }
    }

    fun selectSource(source: QuizSource) {
        viewModelScope.launch {
            preferencesRepository.setLastQuizSource(source)
        }
    }

    fun selectQuestionCount(count: Int?) {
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
                    _events.send(QuizEvent.TtsUnavailable)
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

    fun startQuiz(customTargets: List<QuizTarget>? = null) {
        autoAdvanceJob?.cancel()
        val state = _uiState.value
        if (customTargets == null && !state.canStartQuiz) return
        if (state.selectedQuizType == QuizType.LISTENING_TO_KANA && state.ttsStatus != TtsStatus.READY) {
            if (state.ttsStatus != TtsStatus.INITIALIZING) {
                viewModelScope.launch { _events.send(QuizEvent.TtsUnavailable) }
            }
            return
        }

        val questions = quizGenerator.generateQuiz(
            allItems = latestAllItems,
            studyFilter = latestStudyFilter,
            source = state.selectedSource,
            quizType = state.selectedQuizType,
            questionCount = if (customTargets != null) null else state.selectedQuestionCount,
            customTargets = customTargets
        )
        if (questions.isEmpty()) return

        val next = _uiState.updateAndGet {
            it.copy(
                phase = QuizPhase.IN_PROGRESS,
                questions = questions,
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                correctAnswersCount = 0,
                missedTargets = emptyList()
            )
        }
        persistQuizState(next)

        if (state.selectedQuizType == QuizType.LISTENING_TO_KANA &&
            !ttsManager.speak(questions.first().target.hiragana)
        ) {
            viewModelScope.launch { _events.send(QuizEvent.TtsUnavailable) }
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

        val targetPair = QuizTarget(question.target, question.script)
        val updatedMissed = if (!option.isCorrect && state.missedTargets.none {
                it.character.id == targetPair.character.id && it.script == targetPair.script
            }
        ) {
            state.missedTargets + targetPair
        } else {
            state.missedTargets
        }

        val next = _uiState.updateAndGet {
            it.copy(
                selectedOptionIndex = optionIndex,
                correctAnswersCount = if (option.isCorrect) it.correctAnswersCount + 1 else it.correctAnswersCount,
                missedTargets = updatedMissed
            )
        }
        persistQuizState(next)

        val spokenUtteranceId = if (question.quizType != QuizType.LISTENING_TO_KANA && state.autoPlayQuizTts) {
            ttsManager.speakWithUtteranceId(question.target.hiragana)
        } else {
            null
        }

        val alreadyMissedInSession = state.missedTargets.any { it.character.id == question.target.id }

        viewModelScope.launch {
            kanaRepository.recordQuizAnswer(
                characterId = question.target.id,
                isCorrect = option.isCorrect,
                clearWeakOnCorrect = !alreadyMissedInSession
            )
        }

        if (option.isCorrect && state.autoAdvanceOnCorrect) {
            val expectedQuestionIndex = state.currentQuestionIndex
            autoAdvanceJob?.cancel()
            autoAdvanceJob = viewModelScope.launch {
                val minDelayJob = launch { delay(1_100L) }
                if (spokenUtteranceId != null) {
                    ttsManager.awaitUtteranceDone(spokenUtteranceId, timeoutMillis = 1800L)
                }
                minDelayJob.join()
                advanceQuestionInternal(expectedQuestionIndex = expectedQuestionIndex)
            }
        }
    }

    fun nextQuestion() {
        advanceQuestionInternal(expectedQuestionIndex = null)
    }

    private fun advanceQuestionInternal(expectedQuestionIndex: Int?) {
        if (expectedQuestionIndex == null) {
            autoAdvanceJob?.cancel()
        }
        val state = _uiState.value
        if (state.phase != QuizPhase.IN_PROGRESS) return
        if (expectedQuestionIndex != null &&
            (state.currentQuestionIndex != expectedQuestionIndex || state.selectedOptionIndex == null)
        ) {
            return
        }
        ttsManager.stop()

        if (state.isLastQuestion) {
            val next = _uiState.updateAndGet {
                it.copy(phase = QuizPhase.RESULT)
            }
            persistQuizState(next)
        } else {
            val nextIdx = state.currentQuestionIndex + 1
            val next = _uiState.updateAndGet {
                it.copy(
                    currentQuestionIndex = nextIdx,
                    selectedOptionIndex = null
                )
            }
            persistQuizState(next)
            val nextQuestion = state.questions.getOrNull(nextIdx)
            if (nextQuestion != null &&
                nextQuestion.quizType == QuizType.LISTENING_TO_KANA &&
                !ttsManager.speak(nextQuestion.target.hiragana)
            ) {
                viewModelScope.launch { _events.send(QuizEvent.TtsUnavailable) }
            }
        }
    }

    fun speakCurrentQuestion() {
        autoAdvanceJob?.cancel()
        val question = _uiState.value.currentQuestion ?: return
        val spoken = ttsManager.speak(question.target.hiragana)
        if (!spoken) {
            viewModelScope.launch { _events.send(QuizEvent.TtsUnavailable) }
        }
    }

    fun speakCharacter(character: KanaCharacter) {
        val spoken = ttsManager.speak(character.hiragana)
        if (!spoken) {
            viewModelScope.launch { _events.send(QuizEvent.TtsUnavailable) }
        }
    }

    fun toggleBookmark(characterId: Int) {
        autoAdvanceJob?.cancel()
        viewModelScope.launch {
            kanaRepository.toggleBookmark(characterId)
        }
    }

    fun toggleWeakFlag(characterId: Int) {
        autoAdvanceJob?.cancel()
        viewModelScope.launch {
            kanaRepository.toggleWeakFlag(characterId)
        }
    }

    fun retryMissedCharacters() {
        val missed = _uiState.value.missedTargets
        if (missed.isEmpty()) return
        startQuiz(customTargets = missed)
    }

    fun prepareWeakFlashcardReview() {
        if (navigationJob?.isActive == true) return
        navigationJob = viewModelScope.launch {
            preferencesRepository.setReviewFilterMode(ReviewFilterMode.WEAK)
            _events.send(QuizEvent.NavigateToFlashcard)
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
        val next = _uiState.updateAndGet {
            it.copy(
                phase = QuizPhase.SETUP,
                selectedQuizType = latestPreferences.lastQuizType,
                selectedSource = latestPreferences.lastQuizSource,
                selectedQuestionCount = latestPreferences.lastQuizQuestionCount,
                questions = emptyList(),
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                correctAnswersCount = 0,
                missedTargets = emptyList()
            )
        }
        persistQuizState(next)
    }
}
