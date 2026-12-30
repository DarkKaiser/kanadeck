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
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

sealed interface KanaChartEvent {
    data object TtsUnavailable : KanaChartEvent
    data object NavigateToFlashcard : KanaChartEvent
    data object NavigateToQuiz : KanaChartEvent
}

data class KanaDetailUiState(
    val item: KanaItemWithProgress,
    val fontStyle: KanaFontStyle,
    val canSelectPrevious: Boolean,
    val canSelectNext: Boolean
)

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
    val totalCorrect: Int = 0,
    val totalAttempts: Int = 0,
    val overallAccuracyPercent: Int = 0,
    val filteredOrderedIds: List<Int> = emptyList()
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
    val totalCorrect: Int,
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

    private val initialStatusFilter: ReviewFilterMode = savedStateHandle
        .get<String>(KEY_STATUS_FILTER)
        ?.let { runCatching { ReviewFilterMode.valueOf(it) }.getOrNull() }
        ?: ReviewFilterMode.ALL
    private val initialSearchQuery: String = savedStateHandle.get<String>(KEY_SEARCH_QUERY).orEmpty()
    private val initialDetailNavIds: List<Int> = savedStateHandle
        .get<IntArray?>(KEY_DETAIL_NAV_IDS)
        ?.toList()
        .orEmpty()

    private val statusFilter: StateFlow<ReviewFilterMode> = savedStateHandle
        .getStateFlow(KEY_STATUS_FILTER, initialStatusFilter.name)
        .map { raw -> runCatching { ReviewFilterMode.valueOf(raw) }.getOrDefault(ReviewFilterMode.ALL) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialStatusFilter)
    private val searchQuery: StateFlow<String> = savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, initialSearchQuery)
    private val selectedCharacterId: StateFlow<Int?> = savedStateHandle.getStateFlow(KEY_SELECTED_CHARACTER_ID, null)
    private val detailNavigationIds: StateFlow<List<Int>> = savedStateHandle
        .getStateFlow<IntArray?>(KEY_DETAIL_NAV_IDS, null)
        .map { it?.toList().orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialDetailNavIds)

    private var navigationJob: Job? = null

    private val _events = Channel<KanaChartEvent>(Channel.BUFFERED)
    val events: Flow<KanaChartEvent> = _events.receiveAsFlow()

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
        val studiedCount = allItems.count { it.progress.totalAttempts > 0 && !it.progress.needsReview }
        val overallAccuracyPercent = if (totalAttempts == 0) 0 else ((totalCorrect * 100f) / totalAttempts).roundToInt()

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
            totalCorrect = totalCorrect,
            totalAttempts = totalAttempts,
            overallAccuracyPercent = overallAccuracyPercent
        )
    }

    val uiState: StateFlow<KanaChartUiState> = combine(
        chartDataFlow,
        statusFilter,
        searchQuery
    ) { snapshot, filter, query ->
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
            totalCorrect = snapshot.totalCorrect,
            totalAttempts = snapshot.totalAttempts,
            overallAccuracyPercent = snapshot.overallAccuracyPercent,
            filteredOrderedIds = poolIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KanaChartUiState(
            statusFilter = initialStatusFilter,
            searchQuery = initialSearchQuery
        )
    )

    val detailState: StateFlow<KanaDetailUiState?> = combine(
        uiState,
        selectedCharacterId,
        detailNavigationIds
    ) { chartState, detailId, navIds ->
        val currentItem = detailId?.let { id ->
            chartState.allItems.firstOrNull { it.character.id == id }
        } ?: return@combine null
        val activeNavIds = if (navIds.isNotEmpty()) navIds else chartState.filteredOrderedIds
        val currentIdx = activeNavIds.indexOf(currentItem.character.id)
        KanaDetailUiState(
            item = currentItem,
            fontStyle = chartState.fontStyle,
            canSelectPrevious = currentIdx > 0,
            canSelectNext = currentIdx in 0 until activeNavIds.lastIndex
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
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
        val state = uiState.value
        val navIds = if (item.character.id in state.filteredOrderedIds) {
            state.filteredOrderedIds
        } else {
            state.allItems.map { it.character.id }
        }
        savedStateHandle[KEY_DETAIL_NAV_IDS] = navIds.toIntArray()
        savedStateHandle[KEY_SELECTED_CHARACTER_ID] = item.character.id
        if (!ttsManager.speak(item.character.hiragana)) {
            viewModelScope.launch { _events.send(KanaChartEvent.TtsUnavailable) }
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
            viewModelScope.launch { _events.send(KanaChartEvent.TtsUnavailable) }
        }
    }

    fun dismissDetail() {
        savedStateHandle[KEY_SELECTED_CHARACTER_ID] = null
        savedStateHandle[KEY_DETAIL_NAV_IDS] = null
    }

    fun speak(item: KanaItemWithProgress) {
        if (!ttsManager.speak(item.character.hiragana)) {
            viewModelScope.launch { _events.send(KanaChartEvent.TtsUnavailable) }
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

    fun prepareStudyForCurrentFilter() {
        if (navigationJob?.isActive == true) return
        val mode = statusFilter.value
        val currentDisplayMode = uiState.value.displayMode
        navigationJob = viewModelScope.launch {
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
            _events.send(KanaChartEvent.NavigateToFlashcard)
        }
    }

    fun prepareQuizForCurrentFilter() {
        if (navigationJob?.isActive == true) return
        val source = when (statusFilter.value) {
            ReviewFilterMode.BOOKMARKED -> QuizSource.BOOKMARKED_ONLY
            ReviewFilterMode.WEAK -> QuizSource.WEAK_ONLY
            ReviewFilterMode.ALL -> QuizSource.CURRENT_FILTER
        }
        navigationJob = viewModelScope.launch {
            preferencesRepository.setLastQuizSource(source)
            _events.send(KanaChartEvent.NavigateToQuiz)
        }
    }
}
