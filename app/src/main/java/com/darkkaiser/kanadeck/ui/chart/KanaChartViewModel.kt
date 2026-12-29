package com.darkkaiser.kanadeck.ui.chart

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darkkaiser.kanadeck.audio.JapaneseTtsManager
import com.darkkaiser.kanadeck.data.local.prefs.UserPreferencesRepository
import com.darkkaiser.kanadeck.data.model.ChartDisplayMode
import com.darkkaiser.kanadeck.data.model.KanaCategory
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.QuizSource
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.repository.KanaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface KanaChartEvent {
    data object TtsUnavailable : KanaChartEvent
}

data class KanaChartUiState(
    val displayMode: ChartDisplayMode = ChartDisplayMode.HIRAGANA,
    val statusFilter: ReviewFilterMode = ReviewFilterMode.ALL,
    val searchQuery: String = "",
    val fontStyle: KanaFontStyle = KanaFontStyle.SERIF,
    val allItems: List<KanaItemWithProgress> = emptyList(),
    val seionByRow: Map<String, List<KanaItemWithProgress>> = emptyMap(),
    val dakuonByRow: Map<String, List<KanaItemWithProgress>> = emptyMap(),
    val yoonByRow: Map<String, List<KanaItemWithProgress>> = emptyMap(),
    val searchResults: List<KanaItemWithProgress> = emptyList(),
    val bookmarkedCount: Int = 0,
    val weakCount: Int = 0,
    val totalCount: Int = 104,
    val studiedCount: Int = 0,
    val totalAttempts: Int = 0,
    val overallAccuracyPercent: Int = 0,
    val filteredOrderedIds: List<Int> = emptyList(),
    val selectedItem: KanaItemWithProgress? = null,
    val canSelectPrevious: Boolean = false,
    val canSelectNext: Boolean = false
)

private data class ChartDataSnapshot(
    val displayMode: ChartDisplayMode,
    val fontStyle: KanaFontStyle,
    val allItems: List<KanaItemWithProgress>,
    val seionByRow: Map<String, List<KanaItemWithProgress>>,
    val dakuonByRow: Map<String, List<KanaItemWithProgress>>,
    val yoonByRow: Map<String, List<KanaItemWithProgress>>,
    val bookmarkedCount: Int,
    val weakCount: Int,
    val totalCount: Int,
    val studiedCount: Int,
    val totalAttempts: Int,
    val overallAccuracyPercent: Int
)

@HiltViewModel
class KanaChartViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val kanaRepository: KanaRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val ttsManager: JapaneseTtsManager
) : ViewModel() {

    private companion object {
        const val KEY_STATUS_FILTER = "chart_status_filter"
        const val KEY_SEARCH_QUERY = "chart_search_query"
        const val KEY_SELECTED_CHARACTER_ID = "chart_selected_character_id"
        const val KEY_DETAIL_NAV_IDS = "chart_detail_nav_ids"
    }

    private val statusFilter: StateFlow<ReviewFilterMode> = savedStateHandle
        .getStateFlow(KEY_STATUS_FILTER, ReviewFilterMode.ALL.name)
        .map { raw -> runCatching { ReviewFilterMode.valueOf(raw) }.getOrDefault(ReviewFilterMode.ALL) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReviewFilterMode.ALL)
    private val searchQuery: StateFlow<String> = savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, "")
    private val selectedCharacterId: StateFlow<Int?> = savedStateHandle.getStateFlow(KEY_SELECTED_CHARACTER_ID, null)
    private val detailNavigationIds: StateFlow<List<Int>> = savedStateHandle
        .getStateFlow<IntArray?>(KEY_DETAIL_NAV_IDS, null)
        .map { it?.toList().orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _events = MutableSharedFlow<KanaChartEvent>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<KanaChartEvent> = _events.asSharedFlow()

    private val chartDataFlow = combine(
        kanaRepository.observeAllKanaWithProgress(),
        preferencesRepository.userPreferences
    ) { allItems, prefs ->
        val seion = allItems
            .filter { it.character.category == KanaCategory.SEION }
            .groupBy { it.character.chartRowKey }
        val dakuon = allItems
            .filter { it.character.category == KanaCategory.DAKUON_HANDAKUON }
            .groupBy { it.character.chartRowKey }
        val yoon = allItems
            .filter { it.character.category == KanaCategory.YOON }
            .groupBy { it.character.chartRowKey }

        val bookmarkedCount = allItems.count { it.progress.isBookmarked }
        val weakCount = allItems.count { it.progress.needsReview }
        val totalAttempts = allItems.sumOf { it.progress.totalAttempts }
        val totalCorrect = allItems.sumOf { it.progress.correctCount }
        val studiedCount = allItems.count { it.progress.totalAttempts > 0 }
        val overallAccuracyPercent = if (totalAttempts == 0) 0 else ((totalCorrect * 100f) / totalAttempts).toInt()

        ChartDataSnapshot(
            displayMode = prefs.chartDisplayMode,
            fontStyle = prefs.fontStyle,
            allItems = allItems,
            seionByRow = seion,
            dakuonByRow = dakuon,
            yoonByRow = yoon,
            bookmarkedCount = bookmarkedCount,
            weakCount = weakCount,
            totalCount = allItems.size,
            studiedCount = studiedCount,
            totalAttempts = totalAttempts,
            overallAccuracyPercent = overallAccuracyPercent
        )
    }

    val uiState: StateFlow<KanaChartUiState> = combine(
        chartDataFlow,
        statusFilter,
        combine(searchQuery, selectedCharacterId, detailNavigationIds) { query, detailId, navIds ->
            Triple(query, detailId, navIds)
        }
    ) { snapshot, filter, (query, detailId, navIds) ->
        val allItems = snapshot.allItems
        val trimmedQuery = query.trim().lowercase()
        val searchResults = if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            allItems.filter { item ->
                val c = item.character
                c.hiragana.contains(trimmedQuery) ||
                    c.katakana.contains(trimmedQuery) ||
                    c.romaji.lowercase().contains(trimmedQuery) ||
                    c.koreanReading.contains(trimmedQuery)
            }
        }

        val navigationPool = when {
            trimmedQuery.isNotEmpty() -> searchResults
            filter == ReviewFilterMode.BOOKMARKED -> allItems.filter { it.progress.isBookmarked }
            filter == ReviewFilterMode.WEAK -> allItems.filter { it.progress.needsReview }
            else -> allItems
        }
        val poolIds = navigationPool.map { it.character.id }

        val activeNavIds = if (navIds.isNotEmpty()) navIds else poolIds
        val currentItem = detailId?.let { id -> allItems.firstOrNull { it.character.id == id } }
        val currentIdx = currentItem?.let { item ->
            activeNavIds.indexOf(item.character.id)
        } ?: -1

        KanaChartUiState(
            displayMode = snapshot.displayMode,
            statusFilter = filter,
            searchQuery = query,
            fontStyle = snapshot.fontStyle,
            allItems = allItems,
            seionByRow = snapshot.seionByRow,
            dakuonByRow = snapshot.dakuonByRow,
            yoonByRow = snapshot.yoonByRow,
            searchResults = searchResults,
            bookmarkedCount = snapshot.bookmarkedCount,
            weakCount = snapshot.weakCount,
            totalCount = snapshot.totalCount,
            studiedCount = snapshot.studiedCount,
            totalAttempts = snapshot.totalAttempts,
            overallAccuracyPercent = snapshot.overallAccuracyPercent,
            filteredOrderedIds = poolIds,
            selectedItem = currentItem,
            canSelectPrevious = currentIdx > 0,
            canSelectNext = currentIdx in 0 until activeNavIds.lastIndex
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KanaChartUiState()
    )

    fun selectDisplayMode(mode: ChartDisplayMode) {
        viewModelScope.launch {
            preferencesRepository.setChartDisplayMode(mode)
        }
    }

    fun selectStatusFilter(mode: ReviewFilterMode) {
        savedStateHandle[KEY_STATUS_FILTER] = mode.name
    }

    fun updateSearchQuery(query: String) {
        savedStateHandle[KEY_SEARCH_QUERY] = query
    }

    fun onCellClicked(item: KanaItemWithProgress) {
        savedStateHandle[KEY_DETAIL_NAV_IDS] = uiState.value.filteredOrderedIds.toIntArray()
        savedStateHandle[KEY_SELECTED_CHARACTER_ID] = item.character.id
        if (!ttsManager.speak(item.character.hiragana)) {
            viewModelScope.launch { _events.emit(KanaChartEvent.TtsUnavailable) }
        }
    }

    fun selectAdjacentItem(delta: Int) {
        val currentId = selectedCharacterId.value ?: return
        val navIds = detailNavigationIds.value.ifEmpty { uiState.value.filteredOrderedIds }
        if (navIds.isEmpty()) return
        val currentIdx = navIds.indexOf(currentId)
        if (currentIdx == -1) return
        val targetId = navIds.getOrNull(currentIdx + delta) ?: return
        val target = uiState.value.allItems.firstOrNull { it.character.id == targetId } ?: return
        savedStateHandle[KEY_SELECTED_CHARACTER_ID] = target.character.id
        if (!ttsManager.speak(target.character.hiragana)) {
            viewModelScope.launch { _events.emit(KanaChartEvent.TtsUnavailable) }
        }
    }

    fun dismissDetail() {
        savedStateHandle[KEY_SELECTED_CHARACTER_ID] = null
        savedStateHandle[KEY_DETAIL_NAV_IDS] = null
    }

    fun speak(item: KanaItemWithProgress) {
        if (!ttsManager.speak(item.character.hiragana)) {
            viewModelScope.launch { _events.emit(KanaChartEvent.TtsUnavailable) }
        }
    }

    fun stopTts() {
        ttsManager.stop()
    }

    fun toggleBookmark(characterId: Int) {
        viewModelScope.launch {
            kanaRepository.toggleBookmark(characterId)
        }
    }

    fun toggleWeakFlag(characterId: Int) {
        viewModelScope.launch {
            kanaRepository.toggleWeakFlag(characterId)
        }
    }

    fun prepareStudyForCurrentFilter(onReady: () -> Unit) {
        val mode = statusFilter.value
        val currentDisplayMode = uiState.value.displayMode
        viewModelScope.launch {
            val prefs = preferencesRepository.userPreferences.first()
            if (!prefs.studyFilter.hasAnyScript) {
                preferencesRepository.updateStudyFilter(
                    prefs.studyFilter.copy(
                        includeHiragana = currentDisplayMode != ChartDisplayMode.KATAKANA,
                        includeKatakana = currentDisplayMode != ChartDisplayMode.HIRAGANA,
                        reviewFilterMode = mode
                    )
                )
            } else {
                preferencesRepository.setReviewFilterMode(mode)
            }
            onReady()
        }
    }

    fun prepareQuizForCurrentFilter(onReady: () -> Unit) {
        val source = when (statusFilter.value) {
            ReviewFilterMode.BOOKMARKED -> QuizSource.BOOKMARKED_ONLY
            ReviewFilterMode.WEAK -> QuizSource.WEAK_ONLY
            ReviewFilterMode.ALL -> QuizSource.CURRENT_FILTER
        }
        viewModelScope.launch {
            preferencesRepository.setLastQuizSource(source)
            onReady()
        }
    }
}
