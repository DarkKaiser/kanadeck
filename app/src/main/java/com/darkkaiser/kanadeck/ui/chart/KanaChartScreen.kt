package com.darkkaiser.kanadeck.ui.chart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.darkkaiser.kanadeck.R
import com.darkkaiser.kanadeck.data.catalog.KanaCatalog
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaScript
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.ui.common.isKoreanLocale
import com.darkkaiser.kanadeck.ui.common.localizedChipLabel
import com.darkkaiser.kanadeck.ui.common.localizedName
import com.darkkaiser.kanadeck.ui.common.openTtsSettings
import com.darkkaiser.kanadeck.ui.theme.BookmarkGold
import com.darkkaiser.kanadeck.ui.theme.toFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanaChartScreen(
    onNavigateToFlashcard: () -> Unit = {},
    onNavigateToQuiz: () -> Unit = {},
    viewModel: KanaChartViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val seionHeaderIndex = 0
    val dakuonHeaderIndex = 1 + KanaCatalog.seionChartRowsOrder.size
    val yoonHeaderIndex = dakuonHeaderIndex + 1 + KanaCatalog.dakuonChartRowsOrder.size

    val activeSectionIndex by remember(dakuonHeaderIndex, yoonHeaderIndex) {
        derivedStateOf {
            val firstVisible = listState.firstVisibleItemIndex
            when {
                firstVisible >= yoonHeaderIndex -> 2
                firstVisible >= dakuonHeaderIndex -> 1
                else -> 0
            }
        }
    }

    val isFiltered = uiState.statusFilter != ReviewFilterMode.ALL
    val matchesStatus: (KanaItemWithProgress) -> Boolean = { item ->
        when (uiState.statusFilter) {
            ReviewFilterMode.ALL -> true
            ReviewFilterMode.BOOKMARKED -> item.progress.isBookmarked
            ReviewFilterMode.WEAK -> item.progress.needsReview
        }
    }

    val visibleSeionRows = remember(uiState.seionByRow, uiState.statusFilter) {
        if (!isFiltered) {
            KanaCatalog.seionChartRowsOrder
        } else {
            KanaCatalog.seionChartRowsOrder.filter { key ->
                uiState.seionByRow[key].orEmpty().any(matchesStatus)
            }
        }
    }
    val visibleDakuonRows = remember(uiState.dakuonByRow, uiState.statusFilter) {
        if (!isFiltered) {
            KanaCatalog.dakuonChartRowsOrder
        } else {
            KanaCatalog.dakuonChartRowsOrder.filter { key ->
                uiState.dakuonByRow[key].orEmpty().any(matchesStatus)
            }
        }
    }
    val visibleYoonRows = remember(uiState.yoonByRow, uiState.statusFilter) {
        if (!isFiltered) {
            KanaCatalog.yoonChartRowsOrder
        } else {
            KanaCatalog.yoonChartRowsOrder.filter { key ->
                uiState.yoonByRow[key].orEmpty().any(matchesStatus)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopTts()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is KanaChartEvent.TtsUnavailable) {
                val result = snackbarHostState.showSnackbar(
                    message = context.getString(R.string.tts_unavailable_snackbar),
                    actionLabel = context.getString(R.string.quiz_open_tts_settings)
                )
                if (result == SnackbarResult.ActionPerformed) {
                    openTtsSettings(context)
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.chart_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    Row(
                        modifier = Modifier.padding(end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                            Text(
                                text = stringResource(R.string.chart_legend_weak),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = BookmarkGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.chart_legend_bookmarked),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = uiState.selectedScript == KanaScript.HIRAGANA,
                    onClick = { viewModel.selectScript(KanaScript.HIRAGANA) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(text = stringResource(R.string.hiragana_native))
                }
                SegmentedButton(
                    selected = uiState.selectedScript == KanaScript.KATAKANA,
                    onClick = { viewModel.selectScript(KanaScript.KATAKANA) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(text = stringResource(R.string.katakana_native))
                }
            }

            // Overall progress summary (1-line)
            Text(
                text = if (uiState.totalAttempts > 0) {
                    stringResource(
                        R.string.chart_progress_summary,
                        uiState.studiedCount,
                        uiState.totalCount,
                        uiState.overallAccuracyPercent
                    )
                } else {
                    stringResource(
                        R.string.chart_progress_no_attempts,
                        uiState.totalCount
                    )
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )

            // Quick section jump chips (ALL mode) or shortcut buttons (filtered mode)
            if (isFiltered) {
                val filteredCount = if (uiState.statusFilter == ReviewFilterMode.BOOKMARKED) {
                    uiState.bookmarkedCount
                } else {
                    uiState.weakCount
                }
                if (filteredCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.prepareStudyForCurrentFilter(onNavigateToFlashcard) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Style,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.chart_study_filtered),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.prepareQuizForCurrentFilter(onNavigateToQuiz) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Quiz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.chart_quiz_filtered),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    item {
                        FilterChip(
                            selected = activeSectionIndex == 0,
                            onClick = { coroutineScope.launch { listState.animateScrollToItem(seionHeaderIndex) } },
                            label = { Text(stringResource(R.string.category_seion)) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeSectionIndex == 1,
                            onClick = { coroutineScope.launch { listState.animateScrollToItem(dakuonHeaderIndex) } },
                            label = { Text(stringResource(R.string.category_dakuon)) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeSectionIndex == 2,
                            onClick = { coroutineScope.launch { listState.animateScrollToItem(yoonHeaderIndex) } },
                            label = { Text(stringResource(R.string.category_yoon)) }
                        )
                    }
                }
            }

            // Status filter row (horizontally scrollable for large fonts / narrow screens)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.statusFilter == ReviewFilterMode.ALL,
                        onClick = { viewModel.selectStatusFilter(ReviewFilterMode.ALL) },
                        label = { Text(stringResource(R.string.chart_filter_all)) }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.statusFilter == ReviewFilterMode.BOOKMARKED,
                        onClick = { viewModel.selectStatusFilter(ReviewFilterMode.BOOKMARKED) },
                        label = {
                            Text(
                                stringResource(
                                    R.string.chart_filter_bookmarked_count,
                                    uiState.bookmarkedCount
                                )
                            )
                        }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.statusFilter == ReviewFilterMode.WEAK,
                        onClick = { viewModel.selectStatusFilter(ReviewFilterMode.WEAK) },
                        label = {
                            Text(
                                stringResource(
                                    R.string.chart_filter_weak_count,
                                    uiState.weakCount
                                )
                            )
                        }
                    )
                }
            }

            val isEmptyFilter = (uiState.statusFilter == ReviewFilterMode.BOOKMARKED && uiState.bookmarkedCount == 0) ||
                (uiState.statusFilter == ReviewFilterMode.WEAK && uiState.weakCount == 0)
            if (isEmptyFilter) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                if (uiState.statusFilter == ReviewFilterMode.BOOKMARKED) {
                                    R.string.chart_empty_bookmarked
                                } else {
                                    R.string.chart_empty_weak
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.selectStatusFilter(ReviewFilterMode.ALL) }) {
                            Text(stringResource(R.string.chart_show_all))
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Seion section (5 columns)
                if (visibleSeionRows.isNotEmpty()) {
                    item(key = "header_seion") {
                        ChartSectionHeader(
                            title = stringResource(R.string.category_seion),
                            columns = listOf("a", "i", "u", "e", "o")
                        )
                    }
                    items(
                        count = visibleSeionRows.size,
                        key = { "seion_${visibleSeionRows[it]}" }
                    ) { idx ->
                        val rowKey = visibleSeionRows[idx]
                        val rowItems = uiState.seionByRow[rowKey].orEmpty()
                        KanaGridRow(
                            columnCount = 5,
                            items = rowItems,
                            script = uiState.selectedScript,
                            statusFilter = uiState.statusFilter,
                            fontStyle = uiState.fontStyle,
                            onCellClick = viewModel::onCellClicked,
                            onCellLongClick = viewModel::speak
                        )
                    }
                }

                // Dakuon & Handakuon section (5 columns)
                if (visibleDakuonRows.isNotEmpty()) {
                    item(key = "header_dakuon") {
                        if (visibleSeionRows.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        ChartSectionHeader(
                            title = stringResource(R.string.category_dakuon),
                            columns = listOf("a", "i", "u", "e", "o")
                        )
                    }
                    items(
                        count = visibleDakuonRows.size,
                        key = { "dakuon_${visibleDakuonRows[it]}" }
                    ) { idx ->
                        val rowKey = visibleDakuonRows[idx]
                        val rowItems = uiState.dakuonByRow[rowKey].orEmpty()
                        KanaGridRow(
                            columnCount = 5,
                            items = rowItems,
                            script = uiState.selectedScript,
                            statusFilter = uiState.statusFilter,
                            fontStyle = uiState.fontStyle,
                            onCellClick = viewModel::onCellClicked,
                            onCellLongClick = viewModel::speak
                        )
                    }
                }

                // Yoon section (3 columns)
                if (visibleYoonRows.isNotEmpty()) {
                    item(key = "header_yoon") {
                        if (visibleSeionRows.isNotEmpty() || visibleDakuonRows.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        ChartSectionHeader(
                            title = stringResource(R.string.category_yoon),
                            columns = listOf("ya", "yu", "yo")
                        )
                    }
                    items(
                        count = visibleYoonRows.size,
                        key = { "yoon_${visibleYoonRows[it]}" }
                    ) { idx ->
                        val rowKey = visibleYoonRows[idx]
                        val rowItems = uiState.yoonByRow[rowKey].orEmpty()
                        KanaGridRow(
                            columnCount = 3,
                            items = rowItems,
                            script = uiState.selectedScript,
                            statusFilter = uiState.statusFilter,
                            fontStyle = uiState.fontStyle,
                            onCellClick = viewModel::onCellClicked,
                            onCellLongClick = viewModel::speak
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    val selectedItem = uiState.selectedItem
    if (selectedItem != null) {
        KanaDetailBottomSheet(
            item = selectedItem,
            fontStyle = uiState.fontStyle,
            canSelectPrevious = uiState.canSelectPrevious,
            canSelectNext = uiState.canSelectNext,
            onPrevious = { viewModel.selectAdjacentItem(-1) },
            onNext = { viewModel.selectAdjacentItem(1) },
            onSpeak = { viewModel.speak(selectedItem) },
            onToggleBookmark = { viewModel.toggleBookmark(selectedItem.character.id) },
            onToggleWeak = { viewModel.toggleWeakFlag(selectedItem.character.id) },
            onDismiss = viewModel::dismissDetail
        )
    }
}

@Composable
private fun ChartSectionHeader(
    title: String,
    columns: List<String>
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            columns.forEach { col ->
                Text(
                    text = col,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KanaGridRow(
    columnCount: Int,
    items: List<KanaItemWithProgress>,
    script: KanaScript,
    statusFilter: ReviewFilterMode,
    fontStyle: KanaFontStyle,
    onCellClick: (KanaItemWithProgress) -> Unit,
    onCellLongClick: (KanaItemWithProgress) -> Unit
) {
    val byCol = items.associateBy { it.character.columnIndex }
    val isKorean = isKoreanLocale()
    val kanaFont = fontStyle.toFontFamily()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (col in 0 until columnCount) {
            val cellItem = byCol[col]
            if (cellItem == null) {
                Spacer(modifier = Modifier.weight(1f))
            } else {
                val displayText = cellItem.character.textFor(script)
                val matchesFilter = when (statusFilter) {
                    ReviewFilterMode.ALL -> true
                    ReviewFilterMode.BOOKMARKED -> cellItem.progress.isBookmarked
                    ReviewFilterMode.WEAK -> cellItem.progress.needsReview
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 70.dp)
                        .alpha(if (matchesFilter) 1f else 0.25f)
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = { onCellClick(cellItem) },
                            onLongClick = { onCellLongClick(cellItem) }
                        ),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (cellItem.progress.needsReview) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(vertical = 6.dp, horizontal = 2.dp)) {
                        if (cellItem.progress.needsReview) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(4.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                        }
                        if (cellItem.progress.isBookmarked) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = BookmarkGold,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(13.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = displayText,
                                fontFamily = kanaFont,
                                fontSize = if (displayText.length > 1) 20.sp else 24.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isKorean) {
                                    "${cellItem.character.koreanReading} ${cellItem.character.romaji}"
                                } else {
                                    cellItem.character.romaji
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KanaDetailBottomSheet(
    item: KanaItemWithProgress,
    fontStyle: KanaFontStyle,
    canSelectPrevious: Boolean,
    canSelectNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleWeak: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isKorean = isKoreanLocale()
    val kanaFont = fontStyle.toFontFamily()
    val character = item.character
    val progress = item.progress
    val hint = character.disambiguationHint(isKorean)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevious,
                    enabled = canSelectPrevious
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.action_previous)
                    )
                }
                Text(
                    text = "${character.category.localizedName()} · ${character.row.localizedChipLabel()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = onNext,
                    enabled = canSelectNext
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.action_next)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(36.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.hiragana),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = character.hiragana,
                        fontFamily = kanaFont,
                        fontSize = if (character.hiragana.length > 1) 46.sp else 58.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.katakana),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = character.katakana,
                        fontFamily = kanaFont,
                        fontSize = if (character.katakana.length > 1) 46.sp else 58.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = character.formattedReading(isKorean),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )

            if (hint != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.chart_detail_stats),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (progress.totalAttempts == 0) {
                        stringResource(R.string.chart_detail_no_attempts)
                    } else {
                        stringResource(
                            R.string.chart_detail_attempts_format,
                            progress.accuracyPercent,
                            progress.correctCount,
                            progress.wrongCount
                        )
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSpeak,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.cd_speak))
                }
                FilledTonalButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (progress.isBookmarked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = if (progress.isBookmarked) BookmarkGold else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (progress.isBookmarked) R.string.chart_bookmark_remove else R.string.chart_bookmark_add
                        )
                    )
                }
            }

            OutlinedButton(
                onClick = onToggleWeak,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = if (progress.needsReview) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (progress.needsReview) R.string.chart_unmark_weak else R.string.chart_mark_weak
                    )
                )
            }
        }
    }
}
