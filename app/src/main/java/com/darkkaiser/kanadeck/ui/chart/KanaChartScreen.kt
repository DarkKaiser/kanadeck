package com.darkkaiser.kanadeck.ui.chart

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.darkkaiser.kanadeck.R
import com.darkkaiser.kanadeck.data.catalog.KanaCatalog
import com.darkkaiser.kanadeck.data.model.ChartDisplayMode
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.ui.common.ObserveAsEvents
import com.darkkaiser.kanadeck.ui.common.isKoreanLocale
import com.darkkaiser.kanadeck.ui.common.localizedChipLabel
import com.darkkaiser.kanadeck.ui.common.localizedName
import com.darkkaiser.kanadeck.ui.common.openTtsSettings
import com.darkkaiser.kanadeck.ui.theme.BookmarkGold
import com.darkkaiser.kanadeck.ui.theme.BookmarkGoldLabelLight
import com.darkkaiser.kanadeck.ui.theme.toFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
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
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var pendingSearchFocus by remember { mutableStateOf(false) }
    var stickyHeaderHeightPx by remember { mutableIntStateOf(0) }

    val onStatusFilterSelected: (ReviewFilterMode) -> Unit = { mode ->
        if (uiState.statusFilter != mode) {
            viewModel.selectStatusFilter(mode)
            coroutineScope.launch {
                listState.scrollToItem(0)
            }
        }
    }

    BackHandler(enabled = isSearchActive) {
        isSearchActive = false
        pendingSearchFocus = false
        viewModel.updateSearchQuery("")
        focusManager.clearFocus()
    }

    // 일반 모드(!isFiltered) LazyColumn 인덱스:
    // 0: script_selector, 1: status_filter, 2: section_jump_bar, 3: progress_and_actions, 4: header_seion
    val seionHeaderIndex = 4
    val dakuonHeaderIndex = seionHeaderIndex + 1 + KanaCatalog.seionChartRowsOrder.size
    val yoonHeaderIndex = dakuonHeaderIndex + 1 + KanaCatalog.dakuonChartRowsOrder.size

    val activeSectionIndex by remember(dakuonHeaderIndex, yoonHeaderIndex) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val headerOffset = stickyHeaderHeightPx
            val yoonVisible = layoutInfo.visibleItemsInfo.any {
                it.index == yoonHeaderIndex && it.offset <= layoutInfo.viewportEndOffset / 2
            }
            val firstContentIndex = layoutInfo.visibleItemsInfo
                .firstOrNull { it.offset + it.size > headerOffset }
                ?.index ?: listState.firstVisibleItemIndex
            when {
                !listState.canScrollForward && listState.firstVisibleItemIndex > 0 -> 2
                yoonVisible || firstContentIndex >= yoonHeaderIndex -> 2
                firstContentIndex >= dakuonHeaderIndex -> 1
                else -> 0
            }
        }
    }

    val isSearching = isSearchActive && uiState.searchQuery.isNotBlank()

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

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            KanaChartEvent.TtsUnavailable -> {
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.tts_unavailable_snackbar),
                        actionLabel = context.getString(R.string.quiz_open_tts_settings)
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        openTtsSettings(context)
                    }
                }
            }
            KanaChartEvent.NavigateToFlashcard -> onNavigateToFlashcard()
            KanaChartEvent.NavigateToQuiz -> onNavigateToQuiz()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.chart_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (isSearchActive) {
                                isSearchActive = false
                                pendingSearchFocus = false
                                viewModel.updateSearchQuery("")
                                focusManager.clearFocus()
                            } else {
                                pendingSearchFocus = true
                                isSearchActive = true
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = stringResource(
                                if (isSearchActive) R.string.close else R.string.cd_search
                            )
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val scriptSelectorRow: @Composable (Modifier) -> Unit = { selectorModifier ->
            SingleChoiceSegmentedButtonRow(modifier = selectorModifier) {
                SegmentedButton(
                    selected = uiState.displayMode == ChartDisplayMode.HIRAGANA,
                    onClick = { viewModel.selectDisplayMode(ChartDisplayMode.HIRAGANA) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3)
                ) {
                    Text(
                        text = stringResource(R.string.hiragana),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SegmentedButton(
                    selected = uiState.displayMode == ChartDisplayMode.KATAKANA,
                    onClick = { viewModel.selectDisplayMode(ChartDisplayMode.KATAKANA) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3)
                ) {
                    Text(
                        text = stringResource(R.string.katakana),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SegmentedButton(
                    selected = uiState.displayMode == ChartDisplayMode.BOTH,
                    onClick = { viewModel.selectDisplayMode(ChartDisplayMode.BOTH) },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3)
                ) {
                    Text(
                        text = stringResource(R.string.chart_script_both),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val sectionJumpBar: @Composable (isSticky: Boolean) -> Unit = { isSticky ->
            val sections = listOf(
                Triple(0, R.string.chart_section_seion, seionHeaderIndex),
                Triple(1, R.string.chart_section_dakuon, dakuonHeaderIndex),
                Triple(2, R.string.chart_section_yoon, yoonHeaderIndex)
            )
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .onSizeChanged { size ->
                            stickyHeaderHeightPx = if (isSticky) size.height else 0
                        },
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(count = sections.size, key = { sections[it].first }) { itemIdx ->
                        val (idx, labelRes, targetIndex) = sections[itemIdx]
                        FilterChip(
                            selected = activeSectionIndex == idx,
                            onClick = {
                                coroutineScope.launch {
                                    listState.animateScrollToItem(
                                        index = targetIndex,
                                        scrollOffset = if (isSticky) -stickyHeaderHeightPx else 0
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isLandscape = maxWidth > maxHeight
            val fontScale = LocalDensity.current.fontScale
            val gridContentWidthDp = (maxWidth - 32.dp).value
            val cellWidth5Col = (gridContentWidthDp - 24f) / 5f
            val cellWidth3Col = (gridContentWidthDp - 12f) / 3f
            val stackBothFor5Col = uiState.displayMode == ChartDisplayMode.BOTH &&
                (cellWidth5Col < 72f || fontScale > 1.2f)
            val stackBothFor3Col = uiState.displayMode == ChartDisplayMode.BOTH &&
                (cellWidth3Col < 72f || fontScale > 1.2f)
            Column(modifier = Modifier.fillMaxSize()) {
                if (isSearchActive) {
                    LaunchedEffect(pendingSearchFocus) {
                        if (pendingSearchFocus && viewModel.detailState.value == null) {
                            pendingSearchFocus = false
                            runCatching { searchFocusRequester.requestFocus() }
                        }
                    }
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.chart_search_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .focusRequester(searchFocusRequester)
                    )
                }

                if (isSearching) {
                    if (!isLandscape) {
                        scriptSelectorRow(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                        )
                    }
                    if (uiState.searchResults.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .imePadding()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.chart_search_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        val cols = if (uiState.displayMode == ChartDisplayMode.BOTH) 3 else 5
                        val rows = remember(uiState.searchResults, cols) {
                            uiState.searchResults.chunked(cols)
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .imePadding(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                count = rows.size,
                                key = { "search_row_${rows[it].first().character.id}" }
                            ) { idx ->
                                val rowItems = rows[idx]
                                SearchResultGridRow(
                                    columnCount = cols,
                                    items = rowItems,
                                    displayMode = uiState.displayMode,
                                    stackBothVertically = if (cols == 3) stackBothFor3Col else stackBothFor5Col,
                                    fontStyle = uiState.fontStyle,
                                    onCellClick = { item ->
                                        focusManager.clearFocus()
                                        viewModel.onCellClicked(item)
                                    },
                                    onCellLongClick = viewModel::speak
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isSearchActive) {
                            item(key = "script_selector") {
                                scriptSelectorRow(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }

                            item(key = "status_filter") {
                                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        item {
                                            FilterChip(
                                                selected = uiState.statusFilter == ReviewFilterMode.ALL,
                                                onClick = { onStatusFilterSelected(ReviewFilterMode.ALL) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.GridView,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                                                    )
                                                },
                                                label = { Text(stringResource(R.string.chart_filter_all)) }
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = uiState.statusFilter == ReviewFilterMode.WEAK,
                                                onClick = { onStatusFilterSelected(ReviewFilterMode.WEAK) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Flag,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                                                    )
                                                },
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
                                        item {
                                            FilterChip(
                                                selected = uiState.statusFilter == ReviewFilterMode.BOOKMARKED,
                                                onClick = { onStatusFilterSelected(ReviewFilterMode.BOOKMARKED) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Star,
                                                        contentDescription = null,
                                                        tint = BookmarkGold,
                                                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                                                    )
                                                },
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
                                    }
                                }
                            }

                            if (!isFiltered) {
                                if (isLandscape) {
                                    item(key = "section_jump_bar") {
                                        sectionJumpBar(false)
                                    }
                                } else {
                                    stickyHeader(key = "section_jump_bar") {
                                        sectionJumpBar(true)
                                    }
                                }
                            }
                        }

                        item(key = "progress_and_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (uiState.totalAttempts > 0) {
                                    stringResource(
                                        R.string.chart_progress_summary,
                                        uiState.studiedCount,
                                        uiState.totalCount,
                                        uiState.overallAccuracyPercent,
                                        uiState.totalCorrect,
                                        uiState.totalAttempts
                                    )
                                } else {
                                    stringResource(
                                        R.string.chart_progress_no_attempts,
                                        uiState.totalCount
                                    )
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                        ),
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier.size(9.dp)
                                    ) {}
                                    Text(
                                        text = stringResource(R.string.chart_legend_studied),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (isFiltered) {
                            val filteredCount = if (uiState.statusFilter == ReviewFilterMode.BOOKMARKED) {
                                uiState.bookmarkedCount
                            } else {
                                uiState.weakCount
                            }
                            if (filteredCount > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = viewModel::prepareStudyForCurrentFilter,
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
                                        onClick = viewModel::prepareQuizForCurrentFilter,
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
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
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
                                        TextButton(onClick = { onStatusFilterSelected(ReviewFilterMode.ALL) }) {
                                            Text(stringResource(R.string.chart_show_all))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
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
                            displayMode = uiState.displayMode,
                            stackBothVertically = stackBothFor5Col,
                            statusFilter = uiState.statusFilter,
                            fontStyle = uiState.fontStyle,
                            onCellClick = { item ->
                                focusManager.clearFocus()
                                viewModel.onCellClicked(item)
                            },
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
                            displayMode = uiState.displayMode,
                            stackBothVertically = stackBothFor5Col,
                            statusFilter = uiState.statusFilter,
                            fontStyle = uiState.fontStyle,
                            onCellClick = { item ->
                                focusManager.clearFocus()
                                viewModel.onCellClicked(item)
                            },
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
                            displayMode = uiState.displayMode,
                            stackBothVertically = stackBothFor3Col,
                            statusFilter = uiState.statusFilter,
                            fontStyle = uiState.fontStyle,
                            onCellClick = { item ->
                                focusManager.clearFocus()
                                viewModel.onCellClicked(item)
                            },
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
        }
    }

    KanaDetailBottomSheetHost(viewModel = viewModel)
}

@Composable
private fun KanaDetailBottomSheetHost(viewModel: KanaChartViewModel) {
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val currentDetail = detailState ?: return
    KanaDetailBottomSheet(
        item = currentDetail.item,
        fontStyle = currentDetail.fontStyle,
        canSelectPrevious = currentDetail.canSelectPrevious,
        canSelectNext = currentDetail.canSelectNext,
        onPrevious = { viewModel.selectAdjacentItem(-1) },
        onNext = { viewModel.selectAdjacentItem(1) },
        onSpeak = { viewModel.speak(currentDetail.item) },
        onToggleBookmark = { viewModel.toggleBookmark(currentDetail.item.character.id) },
        onToggleWeak = { viewModel.toggleWeakFlag(currentDetail.item.character.id) },
        onDismiss = viewModel::dismissDetail
    )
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
private fun SearchResultGridRow(
    columnCount: Int,
    items: List<KanaItemWithProgress>,
    displayMode: ChartDisplayMode,
    stackBothVertically: Boolean,
    fontStyle: KanaFontStyle,
    onCellClick: (KanaItemWithProgress) -> Unit,
    onCellLongClick: (KanaItemWithProgress) -> Unit
) {
    val isKorean = isKoreanLocale()
    val kanaFont = fontStyle.toFontFamily()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (col in 0 until columnCount) {
            val cellItem = items.getOrNull(col)
            if (cellItem == null) {
                Spacer(modifier = Modifier.weight(1f))
            } else {
                KanaCellCard(
                    cellItem = cellItem,
                    displayMode = displayMode,
                    stackBothVertically = stackBothVertically,
                    isMatchesFilter = true,
                    isKorean = isKorean,
                    kanaFont = kanaFont,
                    onClick = { onCellClick(cellItem) },
                    onLongClick = { onCellLongClick(cellItem) },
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
    displayMode: ChartDisplayMode,
    stackBothVertically: Boolean,
    statusFilter: ReviewFilterMode,
    fontStyle: KanaFontStyle,
    onCellClick: (KanaItemWithProgress) -> Unit,
    onCellLongClick: (KanaItemWithProgress) -> Unit
) {
    val byCol = remember(items) { items.associateBy { it.character.columnIndex } }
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
                val matchesFilter = when (statusFilter) {
                    ReviewFilterMode.ALL -> true
                    ReviewFilterMode.BOOKMARKED -> cellItem.progress.isBookmarked
                    ReviewFilterMode.WEAK -> cellItem.progress.needsReview
                }
                KanaCellCard(
                    cellItem = cellItem,
                    displayMode = displayMode,
                    stackBothVertically = stackBothVertically,
                    isMatchesFilter = matchesFilter,
                    isKorean = isKorean,
                    kanaFont = kanaFont,
                    onClick = { onCellClick(cellItem) },
                    onLongClick = { onCellLongClick(cellItem) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KanaCellCard(
    cellItem: KanaItemWithProgress,
    displayMode: ChartDisplayMode,
    stackBothVertically: Boolean,
    isMatchesFilter: Boolean,
    isKorean: Boolean,
    kanaFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isStudied = cellItem.progress.totalAttempts > 0 && !cellItem.progress.needsReview
    Surface(
        modifier = modifier
            .heightIn(min = 70.dp)
            .alpha(if (isMatchesFilter) 1f else 0.25f)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(14.dp),
        color = if (isStudied) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.32f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = 1.dp,
            color = when {
                cellItem.progress.needsReview -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                isStudied -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = 6.dp, start = 2.dp, end = 2.dp)
        ) {
            if (cellItem.progress.needsReview || cellItem.progress.isBookmarked) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(13.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (cellItem.progress.needsReview) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (cellItem.progress.isBookmarked) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = BookmarkGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = if (cellItem.progress.needsReview || cellItem.progress.isBookmarked) 6.dp else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (displayMode == ChartDisplayMode.BOTH) {
                    val isYoon = cellItem.character.hiragana.length > 1
                    val bothFontSize = when {
                        stackBothVertically && isYoon -> 14.sp
                        stackBothVertically -> 17.sp
                        isYoon -> 13.sp
                        else -> 18.sp
                    }
                    if (stackBothVertically) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = cellItem.character.hiragana,
                                fontFamily = kanaFont,
                                fontSize = bothFontSize,
                                lineHeight = bothFontSize * 1.15f,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cellItem.character.katakana,
                                fontFamily = kanaFont,
                                fontSize = bothFontSize,
                                lineHeight = bothFontSize * 1.15f,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cellItem.character.hiragana,
                                fontFamily = kanaFont,
                                fontSize = bothFontSize,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cellItem.character.katakana,
                                fontFamily = kanaFont,
                                fontSize = bothFontSize,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    val displayText = if (displayMode == ChartDisplayMode.HIRAGANA) {
                        cellItem.character.hiragana
                    } else {
                        cellItem.character.katakana
                    }
                    Text(
                        text = displayText,
                        fontFamily = kanaFont,
                        fontSize = if (displayText.length > 1) 20.sp else 24.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSpeak,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.chart_detail_speak),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
                val bookmarkLabelColor = if (progress.isBookmarked) {
                    if (isLightTheme) BookmarkGoldLabelLight else BookmarkGold
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
                OutlinedButton(
                    onClick = onToggleBookmark,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (progress.isBookmarked) {
                            BookmarkGold.copy(alpha = 0.16f)
                        } else {
                            Color.Transparent
                        },
                        contentColor = bookmarkLabelColor
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (progress.isBookmarked) {
                            BookmarkGold.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (progress.isBookmarked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = if (progress.isBookmarked) BookmarkGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.chart_bookmark_add_short),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = onToggleWeak,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (progress.needsReview) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        Color.Transparent
                    },
                    contentColor = if (progress.needsReview) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (progress.needsReview) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (progress.needsReview) Icons.Rounded.Flag else Icons.Outlined.Flag,
                    contentDescription = null,
                    tint = if (progress.needsReview) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.review_weak))
            }
        }
    }
}
