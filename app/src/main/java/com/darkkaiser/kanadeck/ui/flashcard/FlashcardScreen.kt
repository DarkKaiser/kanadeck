package com.darkkaiser.kanadeck.ui.flashcard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.darkkaiser.kanadeck.R
import com.darkkaiser.kanadeck.data.model.KanaProgress
import com.darkkaiser.kanadeck.data.model.KanaRow
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.model.StudyFilter
import com.darkkaiser.kanadeck.ui.common.ObserveAsEvents
import com.darkkaiser.kanadeck.ui.common.openTtsSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardScreen(
    refreshTrigger: Int = 0,
    onRefreshTriggerConsumed: () -> Unit = {},
    viewModel: FlashcardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger > 0) {
            viewModel.refreshDeckIfNeeded()
            onRefreshTriggerConsumed()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopTts()
        }
    }

    ObserveAsEvents(viewModel.events) { event ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            when (event) {
                FlashcardEvent.RoundCompleted -> {
                    snackbarHostState.showSnackbar(context.getString(R.string.round_completed_snackbar))
                }
                FlashcardEvent.DeckShuffled -> {
                    val message = context.getString(R.string.action_shuffled_snackbar)
                    val dismissJob = coroutineScope.launch {
                        delay(3_000L)
                        val current = snackbarHostState.currentSnackbarData
                        if (current?.visuals?.message == message) {
                            current.dismiss()
                        }
                    }
                    val result = snackbarHostState.showSnackbar(
                        message = message,
                        actionLabel = context.getString(R.string.action_undo),
                        duration = SnackbarDuration.Short
                    )
                    dismissJob.cancel()
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoShuffle()
                    }
                }
                FlashcardEvent.TtsUnavailable -> {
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
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.flashcard_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(
                        onClick = viewModel::shuffleDeck,
                        enabled = uiState.deck.size > 1
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.action_shuffle)
                        )
                    }
                    FilledTonalButton(
                        onClick = { showFilterSheet = true },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.filter_button))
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            val isLandscape = maxWidth > maxHeight
            val currentCard = uiState.currentCard

            if (currentCard == null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    FilterSummaryRow(
                        filter = uiState.studyFilter,
                        alwaysShowReading = uiState.alwaysShowReading,
                        autoPlayTts = uiState.autoPlayTts,
                        onOpenFilter = { showFilterSheet = true },
                        onClearReviewMode = viewModel::clearReviewFilterMode,
                        onToggleReading = { viewModel.setAlwaysShowReading(!uiState.alwaysShowReading) },
                        onToggleAutoTts = { viewModel.setAutoPlayTts(!uiState.autoPlayTts) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (uiState.isLoaded) {
                        EmptyDeckView(
                            filter = uiState.studyFilter,
                            onResetFilter = viewModel::resetStudyFilter,
                            onOpenFilter = { showFilterSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            } else {
                val progressRow: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LinearProgressIndicator(
                            progress = { (uiState.currentIndex + 1).toFloat() / uiState.deck.size.toFloat() },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "${uiState.currentIndex + 1} / ${uiState.deck.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val bottomActionBar: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = viewModel::previousCard,
                            enabled = uiState.canGoPrevious,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_previous),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = viewModel::nextCard,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (uiState.isLastCard) R.string.action_reshuffle_round else R.string.action_next
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (uiState.isLastCard) {
                                    Icons.Rounded.Refresh
                                } else {
                                    Icons.AutoMirrored.Rounded.ArrowForward
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        key(currentCard.key) {
                            FlipKanaCard(
                                card = currentCard,
                                progress = uiState.currentProgress ?: KanaProgress(currentCard.character.id),
                                isFlipped = uiState.isFlipped,
                                alwaysShowReading = uiState.alwaysShowReading,
                                fontStyle = uiState.fontStyle,
                                canSwipePrevious = uiState.canGoPrevious,
                                isLastCard = uiState.isLastCard,
                                vibrateOnSwipe = uiState.vibrateOnCardChange,
                                onFlip = viewModel::toggleFlip,
                                onSwipeNext = viewModel::nextCard,
                                onSwipePrevious = viewModel::previousCard,
                                onSpeak = viewModel::speakCurrentCard,
                                onToggleBookmark = viewModel::toggleCurrentBookmark,
                                onToggleWeak = viewModel::toggleCurrentWeakFlag,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight()
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilterSummaryRow(
                                    filter = uiState.studyFilter,
                                    alwaysShowReading = uiState.alwaysShowReading,
                                    autoPlayTts = uiState.autoPlayTts,
                                    onOpenFilter = { showFilterSheet = true },
                                    onClearReviewMode = viewModel::clearReviewFilterMode,
                                    onToggleReading = { viewModel.setAlwaysShowReading(!uiState.alwaysShowReading) },
                                    onToggleAutoTts = { viewModel.setAutoPlayTts(!uiState.autoPlayTts) }
                                )
                                progressRow()
                            }
                            if (uiState.showCardNavButtons) {
                                bottomActionBar()
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        FilterSummaryRow(
                            filter = uiState.studyFilter,
                            alwaysShowReading = uiState.alwaysShowReading,
                            autoPlayTts = uiState.autoPlayTts,
                            onOpenFilter = { showFilterSheet = true },
                            onClearReviewMode = viewModel::clearReviewFilterMode,
                            onToggleReading = { viewModel.setAlwaysShowReading(!uiState.alwaysShowReading) },
                            onToggleAutoTts = { viewModel.setAutoPlayTts(!uiState.autoPlayTts) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        progressRow()
                        Spacer(modifier = Modifier.height(12.dp))
                        key(currentCard.key) {
                            FlipKanaCard(
                                card = currentCard,
                                progress = uiState.currentProgress ?: KanaProgress(currentCard.character.id),
                                isFlipped = uiState.isFlipped,
                                alwaysShowReading = uiState.alwaysShowReading,
                                fontStyle = uiState.fontStyle,
                                canSwipePrevious = uiState.canGoPrevious,
                                isLastCard = uiState.isLastCard,
                                vibrateOnSwipe = uiState.vibrateOnCardChange,
                                onFlip = viewModel::toggleFlip,
                                onSwipeNext = viewModel::nextCard,
                                onSwipePrevious = viewModel::previousCard,
                                onSpeak = viewModel::speakCurrentCard,
                                onToggleBookmark = viewModel::toggleCurrentBookmark,
                                onToggleWeak = viewModel::toggleCurrentWeakFlag,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                        if (uiState.showCardNavButtons) {
                            Spacer(modifier = Modifier.height(12.dp))
                            bottomActionBar()
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterBottomSheet(
            currentFilter = uiState.studyFilter,
            bookmarkedCount = uiState.bookmarkedCount,
            weakCount = uiState.weakCount,
            previewCardCount = viewModel::countCardsForFilter,
            onApply = viewModel::updateStudyFilter,
            onDismiss = { showFilterSheet = false }
        )
    }
}

@Composable
private fun FilterSummaryRow(
    filter: StudyFilter,
    alwaysShowReading: Boolean,
    autoPlayTts: Boolean,
    onOpenFilter: () -> Unit,
    onClearReviewMode: () -> Unit,
    onToggleReading: () -> Unit,
    onToggleAutoTts: () -> Unit
) {
    val activeReviewLabel = when (filter.reviewFilterMode) {
        ReviewFilterMode.BOOKMARKED -> stringResource(R.string.review_bookmarked)
        ReviewFilterMode.WEAK -> stringResource(R.string.review_weak)
        ReviewFilterMode.ALL -> null
    }

    val tags = buildList {
        if (filter.includeHiragana && filter.includeKatakana) {
            add("${stringResource(R.string.hiragana)}·${stringResource(R.string.katakana)}")
        } else if (filter.includeHiragana) {
            add(stringResource(R.string.hiragana))
        } else if (filter.includeKatakana) {
            add(stringResource(R.string.katakana))
        }

        if (filter.reviewFilterMode == ReviewFilterMode.ALL) {
            if (filter.includeSeion) add(stringResource(R.string.category_seion))
            if (filter.includeDakuonHandakuon) add(stringResource(R.string.category_dakuon))
            if (filter.includeYoon) add(stringResource(R.string.category_yoon))
            if (!filter.isAllRowsSelected && filter.selectedRows.isNotEmpty()) {
                add(
                    stringResource(
                        R.string.filter_rows_selected_format,
                        filter.selectedRows.size,
                        KanaRow.entries.size
                    )
                )
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeReviewLabel != null) {
                    item(key = "active_review_mode") {
                        val containerColor = if (filter.reviewFilterMode == ReviewFilterMode.WEAK) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                        val labelColor = if (filter.reviewFilterMode == ReviewFilterMode.WEAK) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        val leadingIcon = if (filter.reviewFilterMode == ReviewFilterMode.WEAK) {
                            Icons.Rounded.Flag
                        } else {
                            Icons.Rounded.Star
                        }
                        InputChip(
                            selected = true,
                            onClick = onClearReviewMode,
                            leadingIcon = {
                                Icon(
                                    imageVector = leadingIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = activeReviewLabel,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.close),
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = InputChipDefaults.inputChipColors(
                                selectedContainerColor = containerColor,
                                selectedLeadingIconColor = labelColor,
                                selectedLabelColor = labelColor,
                                selectedTrailingIconColor = labelColor
                            ),
                            border = null
                        )
                    }
                    item(key = "active_review_divider") {
                        VerticalDivider(
                            modifier = Modifier.height(20.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
                item {
                    FilterChip(
                        selected = alwaysShowReading,
                        onClick = onToggleReading,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.flashcard_quick_reading),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
                item {
                    FilterChip(
                        selected = autoPlayTts,
                        onClick = onToggleAutoTts,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.flashcard_quick_auto_tts),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }
        }
        if (tags.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenFilter)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.flashcard_scope_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = tags.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EmptyDeckView(
    filter: StudyFilter,
    onResetFilter: () -> Unit,
    onOpenFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val message = when {
        !filter.hasAnyScript -> stringResource(R.string.empty_deck_no_script)
        filter.reviewFilterMode == ReviewFilterMode.BOOKMARKED -> stringResource(R.string.empty_deck_bookmarked)
        filter.reviewFilterMode == ReviewFilterMode.WEAK -> stringResource(R.string.empty_deck_weak)
        else -> stringResource(R.string.empty_deck_filter)
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onOpenFilter) {
                        Text(stringResource(R.string.filter_button))
                    }
                    Button(onClick = onResetFilter) {
                        Text(stringResource(R.string.reset_filter_action))
                    }
                }
            }
        }
    }
}
