package com.darkkaiser.kanadeck.ui.chart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darkkaiser.kanadeck.audio.JapaneseTtsManager
import com.darkkaiser.kanadeck.data.local.prefs.UserPreferencesRepository
import com.darkkaiser.kanadeck.data.model.KanaCategory
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaScript
import com.darkkaiser.kanadeck.data.model.QuizSource
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.repository.KanaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface KanaChartEvent {
    data object TtsUnavailable : KanaChartEvent
}

data class KanaChartUiState(
    val selectedScript: KanaScript = KanaScript.HIRAGANA,
    val statusFilter: ReviewFilterMode = ReviewFilterMode.ALL,
    val fontStyle: KanaFontStyle = KanaFontStyle.SERIF,
    val seionByRow: Map<String, List<KanaItemWithProgress>> = emptyMap(),
    val dakuonByRow: Map<String, List<KanaItemWithProgress>> = emptyMap(),
    val yoonByRow: Map<String, List<KanaItemWithProgress>> = emptyMap(),
    val bookmarkedCount: Int = 0,
    val weakCount: Int = 0,
    val totalCount: Int = 104,
    val studiedCount: Int = 0,
    val totalAttempts: Int = 0,
    val overallAccuracyPercent: Int = 0,
    val selectedItem: KanaItemWithProgress? = null,
    val canSelectPrevious: Boolean = false,
    val canSelectNext: Boolean = false
)

@HiltViewModel
class KanaChartViewModel @Inject constructor(
    private val kanaRepository: KanaRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val ttsManager: JapaneseTtsManager
) : ViewModel() {

    private val selectedScript = MutableStateFlow(KanaScript.HIRAGANA)
    private val statusFilter = MutableStateFlow(ReviewFilterMode.ALL)
    private val selectedCharacterId = MutableStateFlow<Int?>(null)

    private var latestFilteredOrderedItems: List<KanaItemWithProgress> = emptyList()

    private val _events = MutableSharedFlow<KanaChartEvent>()
    val events: SharedFlow<KanaChartEvent> = _events.asSharedFlow()

    val uiState: StateFlow<KanaChartUiState> = combine(
        kanaRepository.observeAllKanaWithProgress(),
        preferencesRepository.userPreferences,
        selectedScript,
        statusFilter,
        selectedCharacterId
    ) { allItems, prefs, script, filter, detailId ->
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

        val navigationPool = when (filter) {
            ReviewFilterMode.ALL -> allItems
            ReviewFilterMode.BOOKMARKED -> allItems.filter { it.progress.isBookmarked }
            ReviewFilterMode.WEAK -> allItems.filter { it.progress.needsReview }
        }
        latestFilteredOrderedItems = navigationPool

        val currentItem = detailId?.let { id -> allItems.firstOrNull { it.character.id == id } }
        val currentIdx = currentItem?.let { item ->
            navigationPool.indexOfFirst { it.character.id == item.character.id }
        } ?: -1

        KanaChartUiState(
            selectedScript = script,
            statusFilter = filter,
            fontStyle = prefs.fontStyle,
            seionByRow = seion,
            dakuonByRow = dakuon,
            yoonByRow = yoon,
            bookmarkedCount = bookmarkedCount,
            weakCount = weakCount,
            totalCount = allItems.size,
            studiedCount = studiedCount,
            totalAttempts = totalAttempts,
            overallAccuracyPercent = overallAccuracyPercent,
            selectedItem = currentItem,
            canSelectPrevious = currentIdx > 0,
            canSelectNext = currentIdx in 0 until navigationPool.lastIndex
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KanaChartUiState()
    )

    fun selectScript(script: KanaScript) {
        selectedScript.value = script
    }

    fun selectStatusFilter(mode: ReviewFilterMode) {
        statusFilter.value = mode
    }

    fun onCellClicked(item: KanaItemWithProgress) {
        selectedCharacterId.value = item.character.id
        if (!ttsManager.speak(item.character.hiragana)) {
            viewModelScope.launch { _events.emit(KanaChartEvent.TtsUnavailable) }
        }
    }

    fun selectAdjacentItem(delta: Int) {
        val currentId = selectedCharacterId.value ?: return
        val pool = latestFilteredOrderedItems
        if (pool.isEmpty()) return
        val currentIdx = pool.indexOfFirst { it.character.id == currentId }
        if (currentIdx == -1) return
        val target = pool.getOrNull(currentIdx + delta) ?: return
        selectedCharacterId.value = target.character.id
        if (!ttsManager.speak(target.character.hiragana)) {
            viewModelScope.launch { _events.emit(KanaChartEvent.TtsUnavailable) }
        }
    }

    fun dismissDetail() {
        selectedCharacterId.value = null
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
        viewModelScope.launch {
            preferencesRepository.setReviewFilterMode(mode)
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
