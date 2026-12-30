package com.darkkaiser.kanadeck.ui.flashcard

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darkkaiser.kanadeck.audio.JapaneseTtsManager
import com.darkkaiser.kanadeck.audio.TtsStatus
import com.darkkaiser.kanadeck.data.catalog.KanaCatalog
import com.darkkaiser.kanadeck.data.local.prefs.UserPreferencesRepository
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaProgress
import com.darkkaiser.kanadeck.data.model.KanaScript
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.model.StudyFilter
import com.darkkaiser.kanadeck.data.model.UserPreferences
import com.darkkaiser.kanadeck.data.repository.KanaRepository
import com.darkkaiser.kanadeck.domain.FlashcardCard
import com.darkkaiser.kanadeck.domain.FlashcardDeckGenerator
import com.darkkaiser.kanadeck.util.HapticFeedbackHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FlashcardEvent {
    data object RoundCompleted : FlashcardEvent
    data object DeckShuffled : FlashcardEvent
    data object TtsUnavailable : FlashcardEvent
}

data class FlashcardUiState(
    val isLoaded: Boolean = false,
    val deck: List<FlashcardCard> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val progressMap: Map<Int, KanaProgress> = emptyMap(),
    val studyFilter: StudyFilter = StudyFilter(),
    val alwaysShowReading: Boolean = false,
    val vibrateOnCardChange: Boolean = true,
    val autoPlayTts: Boolean = false,
    val showCardNavButtons: Boolean = true,
    val fontStyle: KanaFontStyle = KanaFontStyle.SERIF,
    val bookmarkedCount: Int = 0,
    val weakCount: Int = 0,
    val ttsStatus: TtsStatus = TtsStatus.INITIALIZING
) {
    val currentCard: FlashcardCard?
        get() = deck.getOrNull(currentIndex)

    val currentProgress: KanaProgress?
        get() = currentCard?.let { progressMap[it.character.id] ?: KanaProgress(it.character.id) }

    val canGoPrevious: Boolean
        get() = deck.isNotEmpty() && currentIndex > 0

    val isLastCard: Boolean
        get() = deck.isNotEmpty() && currentIndex == deck.lastIndex
}

@HiltViewModel
class FlashcardViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val kanaRepository: KanaRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val deckGenerator: FlashcardDeckGenerator,
    private val ttsManager: JapaneseTtsManager,
    private val hapticFeedbackHelper: HapticFeedbackHelper
) : ViewModel() {

    private companion object {
        const val KEY_DECK_KEYS = "flashcard_deck_keys"
        const val KEY_CURRENT_INDEX = "flashcard_current_index"
        const val KEY_IS_FLIPPED = "flashcard_is_flipped"
    }

    private val _uiState = MutableStateFlow(FlashcardUiState())
    val uiState: StateFlow<FlashcardUiState> = _uiState.asStateFlow()

    private val _events = Channel<FlashcardEvent>(Channel.BUFFERED)
    val events: Flow<FlashcardEvent> = _events.receiveAsFlow()

    private data class ShuffleSnapshot(
        val deck: List<FlashcardCard>,
        val currentIndex: Int,
        val isFlipped: Boolean
    )

    private var latestAllItems: List<KanaItemWithProgress> = emptyList()
    private var latestPreferences: UserPreferences = UserPreferences()
    private var appliedFilter: StudyFilter? = null
    private var appliedReviewSignature: Set<Int>? = null
    private var lastShuffleSnapshot: ShuffleSnapshot? = null
    private var attemptedProcessDeathRestore: Boolean = false
    private var refreshJob: Job? = null

    private fun persistDeckState(state: FlashcardUiState) {
        savedStateHandle[KEY_DECK_KEYS] = ArrayList(state.deck.map { it.key })
        savedStateHandle[KEY_CURRENT_INDEX] = state.currentIndex
        savedStateHandle[KEY_IS_FLIPPED] = state.isFlipped
    }

    private fun tryRestoreSavedDeck(
        items: List<KanaItemWithProgress>,
        filter: StudyFilter
    ): Triple<List<FlashcardCard>, Int, Boolean>? {
        val savedKeys = savedStateHandle.get<ArrayList<String>>(KEY_DECK_KEYS) ?: return null
        if (savedKeys.isEmpty()) return null
        val scripts = filter.enabledScripts()
        if (scripts.isEmpty()) return null

        val matchedItems = deckGenerator.filterCharacters(items, filter)
        val expectedKeys = buildSet {
            for (item in matchedItems) {
                for (script in scripts) {
                    add("${item.character.id}_${script.name}")
                }
            }
        }
        if (savedKeys.size != expectedKeys.size || savedKeys.toSet() != expectedKeys) {
            return null
        }

        val restoredDeck = savedKeys.mapNotNull { key ->
            val separatorIdx = key.indexOf('_')
            if (separatorIdx <= 0) return@mapNotNull null
            val charId = key.substring(0, separatorIdx).toIntOrNull() ?: return@mapNotNull null
            val script = runCatching { KanaScript.valueOf(key.substring(separatorIdx + 1)) }.getOrNull()
                ?: return@mapNotNull null
            val character = KanaCatalog.findById(charId) ?: return@mapNotNull null
            FlashcardCard(character = character, script = script)
        }
        if (restoredDeck.size != savedKeys.size) return null

        val restoredIndex = (savedStateHandle.get<Int>(KEY_CURRENT_INDEX) ?: 0)
            .coerceIn(0, restoredDeck.lastIndex)
        val restoredFlipped = savedStateHandle.get<Boolean>(KEY_IS_FLIPPED) ?: false
        return Triple(restoredDeck, restoredIndex, restoredFlipped)
    }

    init {
        viewModelScope.launch {
            combine(
                kanaRepository.observeAllKanaWithProgress(),
                preferencesRepository.userPreferences,
                ttsManager.status
            ) { items, prefs, ttsStatus ->
                Triple(items, prefs, ttsStatus)
            }.collect { (items, prefs, ttsStatus) ->
                latestAllItems = items
                latestPreferences = prefs

                val progressMap = items.associate { it.character.id to it.progress }
                val bookmarkedIds = items.filter { it.progress.isBookmarked }.map { it.character.id }.toSet()
                val weakIds = items.filter { it.progress.needsReview }.map { it.character.id }.toSet()

                val currentReviewIds = when (prefs.studyFilter.reviewFilterMode) {
                    ReviewFilterMode.BOOKMARKED -> bookmarkedIds
                    ReviewFilterMode.WEAK -> weakIds
                    ReviewFilterMode.ALL -> null
                }
                val filterChanged = appliedFilter != prefs.studyFilter
                val reviewMembershipChanged = currentReviewIds != null && appliedReviewSignature != currentReviewIds
                val reviewBecameEmpty = currentReviewIds != null &&
                    currentReviewIds.isEmpty() &&
                    _uiState.value.deck.isNotEmpty()

                val shouldRebuildDeck = filterChanged ||
                    reviewBecameEmpty ||
                    (_uiState.value.deck.isEmpty() && reviewMembershipChanged)

                if (shouldRebuildDeck) {
                    lastShuffleSnapshot = null
                    appliedFilter = prefs.studyFilter
                    appliedReviewSignature = currentReviewIds

                    val restored = if (!attemptedProcessDeathRestore) {
                        attemptedProcessDeathRestore = true
                        tryRestoreSavedDeck(items, prefs.studyFilter)
                    } else {
                        null
                    }
                    attemptedProcessDeathRestore = true

                    val newDeck = restored?.first ?: deckGenerator.buildShuffledDeck(
                        allItems = items,
                        filter = prefs.studyFilter
                    )
                    val newIndex = restored?.second ?: 0
                    val newFlipped = restored?.third ?: false

                    val updated = _uiState.updateAndGet {
                        it.copy(
                            isLoaded = true,
                            deck = newDeck,
                            currentIndex = newIndex,
                            isFlipped = newFlipped,
                            progressMap = progressMap,
                            studyFilter = prefs.studyFilter,
                            alwaysShowReading = prefs.alwaysShowReading,
                            vibrateOnCardChange = prefs.vibrateOnCardChange,
                            autoPlayTts = prefs.autoPlayTts,
                            showCardNavButtons = prefs.showCardNavButtons,
                            fontStyle = prefs.fontStyle,
                            bookmarkedCount = bookmarkedIds.size,
                            weakCount = weakIds.size,
                            ttsStatus = ttsStatus
                        )
                    }
                    persistDeckState(updated)
                } else {
                    _uiState.update {
                        it.copy(
                            isLoaded = true,
                            progressMap = progressMap,
                            studyFilter = prefs.studyFilter,
                            alwaysShowReading = prefs.alwaysShowReading,
                            vibrateOnCardChange = prefs.vibrateOnCardChange,
                            autoPlayTts = prefs.autoPlayTts,
                            showCardNavButtons = prefs.showCardNavButtons,
                            fontStyle = prefs.fontStyle,
                            bookmarkedCount = bookmarkedIds.size,
                            weakCount = weakIds.size,
                            ttsStatus = ttsStatus
                        )
                    }
                }
            }
        }
    }

    fun toggleFlip() {
        val updated = _uiState.updateAndGet { state ->
            if (state.currentCard == null) state else state.copy(isFlipped = !state.isFlipped)
        }
        persistDeckState(updated)
    }

    private fun computeReviewSignature(
        items: List<KanaItemWithProgress>,
        mode: ReviewFilterMode
    ): Set<Int>? = when (mode) {
        ReviewFilterMode.BOOKMARKED -> items.filter { it.progress.isBookmarked }.map { it.character.id }.toSet()
        ReviewFilterMode.WEAK -> items.filter { it.progress.needsReview }.map { it.character.id }.toSet()
        ReviewFilterMode.ALL -> null
    }

    fun nextCard() {
        val state = _uiState.value
        if (state.deck.isEmpty()) return

        if (state.vibrateOnCardChange) {
            hapticFeedbackHelper.performCardTick()
        }

        if (state.currentIndex + 1 < state.deck.size) {
            val nextIndex = state.currentIndex + 1
            val updated = _uiState.updateAndGet {
                it.copy(currentIndex = nextIndex, isFlipped = false)
            }
            persistDeckState(updated)
            if (state.autoPlayTts) {
                state.deck.getOrNull(nextIndex)?.let { ttsManager.speak(it.character.hiragana) }
            }
        } else {
            lastShuffleSnapshot = null
            val lastKey = state.currentCard?.key
            val currentFilter = latestPreferences.studyFilter
            appliedFilter = currentFilter
            appliedReviewSignature = computeReviewSignature(latestAllItems, currentFilter.reviewFilterMode)
            val newDeck = deckGenerator.buildShuffledDeck(
                allItems = latestAllItems,
                filter = currentFilter,
                lastCardKey = lastKey
            )
            val updated = _uiState.updateAndGet {
                it.copy(
                    deck = newDeck,
                    currentIndex = 0,
                    isFlipped = false
                )
            }
            persistDeckState(updated)
            if (newDeck.isNotEmpty()) {
                viewModelScope.launch {
                    _events.send(FlashcardEvent.RoundCompleted)
                }
            }
            if (state.autoPlayTts) {
                newDeck.firstOrNull()?.let { ttsManager.speak(it.character.hiragana) }
            }
        }
    }

    fun previousCard() {
        val state = _uiState.value
        if (!state.canGoPrevious) return

        if (state.vibrateOnCardChange) {
            hapticFeedbackHelper.performCardTick()
        }

        val prevIndex = state.currentIndex - 1
        val updated = _uiState.updateAndGet {
            it.copy(currentIndex = prevIndex, isFlipped = false)
        }
        persistDeckState(updated)
        if (state.autoPlayTts) {
            state.deck.getOrNull(prevIndex)?.let { ttsManager.speak(it.character.hiragana) }
        }
    }

    fun shuffleDeck() {
        val state = _uiState.value
        val currentFilter = latestPreferences.studyFilter
        appliedFilter = currentFilter
        appliedReviewSignature = computeReviewSignature(latestAllItems, currentFilter.reviewFilterMode)
        val newDeck = deckGenerator.buildShuffledDeck(
            allItems = latestAllItems,
            filter = currentFilter,
            lastCardKey = state.currentCard?.key
        )
        if (state.deck.isNotEmpty() && newDeck.isNotEmpty()) {
            lastShuffleSnapshot = ShuffleSnapshot(
                deck = state.deck,
                currentIndex = state.currentIndex,
                isFlipped = state.isFlipped
            )
        }
        if (state.vibrateOnCardChange && newDeck.isNotEmpty()) {
            hapticFeedbackHelper.performCardTick()
        }
        val updated = _uiState.updateAndGet {
            it.copy(
                deck = newDeck,
                currentIndex = 0,
                isFlipped = false
            )
        }
        persistDeckState(updated)
        if (newDeck.isNotEmpty()) {
            viewModelScope.launch {
                _events.send(FlashcardEvent.DeckShuffled)
            }
        }
        if (state.autoPlayTts) {
            newDeck.firstOrNull()?.let { ttsManager.speak(it.character.hiragana) }
        }
    }

    fun undoShuffle() {
        val snapshot = lastShuffleSnapshot ?: return
        lastShuffleSnapshot = null
        val state = _uiState.value
        val currentFilter = latestPreferences.studyFilter
        appliedFilter = currentFilter
        appliedReviewSignature = computeReviewSignature(latestAllItems, currentFilter.reviewFilterMode)
        if (state.vibrateOnCardChange) {
            hapticFeedbackHelper.performCardTick()
        }
        val updated = _uiState.updateAndGet {
            it.copy(
                deck = snapshot.deck,
                currentIndex = snapshot.currentIndex.coerceIn(0, snapshot.deck.lastIndex),
                isFlipped = snapshot.isFlipped
            )
        }
        persistDeckState(updated)
        if (state.autoPlayTts) {
            snapshot.deck.getOrNull(snapshot.currentIndex)?.let {
                ttsManager.speak(it.character.hiragana)
            }
        }
    }

    fun speakCurrentCard() {
        val card = _uiState.value.currentCard ?: return
        val spoken = ttsManager.speak(card.character.hiragana)
        if (!spoken) {
            viewModelScope.launch {
                _events.send(FlashcardEvent.TtsUnavailable)
            }
        }
    }

    fun toggleCurrentBookmark() {
        val state = _uiState.value
        val card = state.currentCard ?: return
        if (state.vibrateOnCardChange) {
            hapticFeedbackHelper.performCardTick()
        }
        viewModelScope.launch {
            kanaRepository.toggleBookmark(card.character.id)
        }
    }

    fun toggleCurrentWeakFlag() {
        val state = _uiState.value
        val card = state.currentCard ?: return
        if (state.vibrateOnCardChange) {
            hapticFeedbackHelper.performCardTick()
        }
        viewModelScope.launch {
            kanaRepository.toggleWeakFlag(card.character.id)
        }
    }

    fun setAlwaysShowReading(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAlwaysShowReading(enabled)
        }
    }

    fun setAutoPlayTts(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoPlayTts(enabled)
            if (enabled) {
                val status = ttsManager.status.value
                if (status == TtsStatus.READY) {
                    _uiState.value.currentCard?.let { card ->
                        if (!ttsManager.speak(card.character.hiragana)) {
                            _events.send(FlashcardEvent.TtsUnavailable)
                        }
                    }
                } else if (status != TtsStatus.INITIALIZING) {
                    _events.send(FlashcardEvent.TtsUnavailable)
                }
            }
        }
    }

    fun refreshDeckIfNeeded() {
        // 초기 로드 및 Process Death 복구는 init의 combine에 위임
        if (appliedFilter == null) return
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val items = kanaRepository.observeAllKanaWithProgress().first()
            val prefs = preferencesRepository.userPreferences.first()
            latestAllItems = items
            latestPreferences = prefs

            val mode = prefs.studyFilter.reviewFilterMode
            if (mode == ReviewFilterMode.ALL) return@launch

            val currentSignature = when (mode) {
                ReviewFilterMode.BOOKMARKED -> items.filter { it.progress.isBookmarked }.map { it.character.id }.toSet()
                ReviewFilterMode.WEAK -> items.filter { it.progress.needsReview }.map { it.character.id }.toSet()
                ReviewFilterMode.ALL -> return@launch
            }

            if (appliedFilter == prefs.studyFilter && appliedReviewSignature == currentSignature) {
                return@launch
            }

            lastShuffleSnapshot = null
            appliedFilter = prefs.studyFilter
            appliedReviewSignature = currentSignature
            val newDeck = deckGenerator.buildShuffledDeck(
                allItems = items,
                filter = prefs.studyFilter
            )
            val updated = _uiState.updateAndGet {
                it.copy(
                    deck = newDeck,
                    currentIndex = 0,
                    isFlipped = false
                )
            }
            persistDeckState(updated)
        }
    }

    fun stopTts() {
        ttsManager.stop()
    }

    fun countCardsForFilter(filter: StudyFilter): Int {
        val scriptsCount = filter.enabledScripts().size
        if (scriptsCount == 0) return 0
        return deckGenerator.filterCharacters(latestAllItems, filter).size * scriptsCount
    }

    fun updateStudyFilter(filter: StudyFilter) {
        viewModelScope.launch {
            preferencesRepository.updateStudyFilter(filter)
        }
    }

    fun clearReviewFilterMode() {
        viewModelScope.launch {
            preferencesRepository.setReviewFilterMode(ReviewFilterMode.ALL)
        }
    }

    fun resetStudyFilter() {
        viewModelScope.launch {
            preferencesRepository.resetStudyFilter()
        }
    }
}
