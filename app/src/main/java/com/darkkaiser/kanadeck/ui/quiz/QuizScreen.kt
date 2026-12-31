package com.darkkaiser.kanadeck.ui.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import com.darkkaiser.kanadeck.R
import com.darkkaiser.kanadeck.audio.TtsStatus
import com.darkkaiser.kanadeck.data.model.KanaCharacter
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaRow
import com.darkkaiser.kanadeck.data.model.QuizSource
import com.darkkaiser.kanadeck.data.model.QuizType
import com.darkkaiser.kanadeck.data.model.StudyFilter
import com.darkkaiser.kanadeck.domain.QuizOption
import com.darkkaiser.kanadeck.domain.QuizQuestion
import com.darkkaiser.kanadeck.ui.common.ObserveAsEvents
import com.darkkaiser.kanadeck.ui.common.isKoreanLocale
import com.darkkaiser.kanadeck.ui.common.openTtsSettings
import com.darkkaiser.kanadeck.ui.flashcard.FilterBottomSheet
import com.darkkaiser.kanadeck.ui.theme.BookmarkGold
import com.darkkaiser.kanadeck.ui.theme.toFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    resetToSetupTrigger: Int = 0,
    onResetToSetupConsumed: () -> Unit = {},
    onQuizInProgressChanged: (Boolean) -> Unit = {},
    onNavigateToFlashcard: () -> Unit = {},
    viewModel: QuizViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(resetToSetupTrigger) {
        if (resetToSetupTrigger > 0) {
            if (uiState.phase != QuizPhase.SETUP) {
                viewModel.resetToSetup()
            }
            onResetToSetupConsumed()
        }
    }

    LaunchedEffect(uiState.phase) {
        onQuizInProgressChanged(uiState.phase == QuizPhase.IN_PROGRESS)
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopTts()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.cancelAutoAdvance()
    }

    BackHandler(enabled = uiState.phase == QuizPhase.IN_PROGRESS) {
        viewModel.cancelAutoAdvance()
        showExitDialog = true
    }
    BackHandler(enabled = uiState.phase == QuizPhase.RESULT) {
        viewModel.resetToSetup()
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            QuizEvent.TtsUnavailable -> {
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
            QuizEvent.NavigateToFlashcard -> onNavigateToFlashcard()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (uiState.phase) {
                            QuizPhase.SETUP -> stringResource(R.string.quiz_title)
                            QuizPhase.IN_PROGRESS -> "${uiState.currentQuestionIndex + 1} / ${uiState.questions.size}"
                            QuizPhase.RESULT -> stringResource(R.string.quiz_result_title)
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    if (uiState.phase == QuizPhase.IN_PROGRESS) {
                        IconButton(
                            onClick = {
                                viewModel.cancelAutoAdvance()
                                showExitDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close)
                            )
                        }
                    }
                },
                actions = {
                    if (uiState.phase == QuizPhase.IN_PROGRESS) {
                        val currentQuestion = uiState.currentQuestion
                        if (currentQuestion != null && currentQuestion.quizType != QuizType.LISTENING_TO_KANA) {
                            IconButton(
                                onClick = { viewModel.setAutoPlayQuizTts(!uiState.autoPlayQuizTts) }
                            ) {
                                Icon(
                                    imageVector = if (uiState.autoPlayQuizTts) {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeOff
                                    },
                                    contentDescription = stringResource(
                                        if (uiState.autoPlayQuizTts) {
                                            R.string.cd_quiz_auto_tts_on
                                        } else {
                                            R.string.cd_quiz_auto_tts_off
                                        }
                                    ),
                                    tint = if (uiState.autoPlayQuizTts) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                        val canShowBookmark = currentQuestion != null && (
                            uiState.selectedOptionIndex != null ||
                                currentQuestion.quizType != QuizType.LISTENING_TO_KANA
                            )
                        if (canShowBookmark) {
                            val currentTarget = currentQuestion.target
                            val isBookmarked = uiState.progressMap[currentTarget.id]?.isBookmarked == true
                            IconButton(onClick = { viewModel.toggleBookmark(currentTarget.id) }) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                                    contentDescription = stringResource(R.string.cd_bookmark),
                                    tint = if (isBookmarked) BookmarkGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = if (uiState.phase == QuizPhase.IN_PROGRESS) {
                    Modifier.navigationBarsPadding()
                } else {
                    Modifier
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.phase) {
                QuizPhase.SETUP -> QuizSetupContent(
                    uiState = uiState,
                    onSelectType = viewModel::selectQuizType,
                    onSelectSource = viewModel::selectSource,
                    onSelectCount = viewModel::selectQuestionCount,
                    onToggleAutoAdvance = viewModel::setAutoAdvanceOnCorrect,
                    onToggleAutoPlayTts = viewModel::setAutoPlayQuizTts,
                    onOpenFilter = { showFilterSheet = true },
                    onOpenTtsSettings = { openTtsSettings(context) },
                    onStart = { viewModel.startQuiz() }
                )

                QuizPhase.IN_PROGRESS -> {
                    val question = uiState.currentQuestion
                    if (question != null) {
                        QuizInProgressContent(
                            question = question,
                            progress = (uiState.currentQuestionIndex + 1).toFloat() / uiState.questions.size.toFloat(),
                            selectedOptionIndex = uiState.selectedOptionIndex,
                            isLastQuestion = uiState.isLastQuestion,
                            fontStyle = uiState.fontStyle,
                            onSelectOption = viewModel::selectOption,
                            onSpeak = viewModel::speakCurrentQuestion,
                            onNext = viewModel::nextQuestion
                        )
                    }
                }

                QuizPhase.RESULT -> QuizResultContent(
                    uiState = uiState,
                    onSpeakCharacter = viewModel::speakCharacter,
                    onToggleWeak = viewModel::toggleWeakFlag,
                    onToggleBookmark = viewModel::toggleBookmark,
                    onRetryMissed = viewModel::retryMissedCharacters,
                    onReviewMissedInFlashcards = viewModel::prepareWeakFlashcardReview,
                    onNewQuiz = viewModel::resetToSetup
                )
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
            onDismiss = { showFilterSheet = false },
            showReviewModeSection = false,
            showCategoryAndRowSections = uiState.selectedSource == QuizSource.CURRENT_FILTER
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(stringResource(R.string.quiz_exit_confirm_title)) },
            text = { Text(stringResource(R.string.quiz_exit_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        viewModel.resetToSetup()
                    }
                ) {
                    Text(stringResource(R.string.quiz_exit_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun QuizSetupContent(
    uiState: QuizUiState,
    onSelectType: (QuizType) -> Unit,
    onSelectSource: (QuizSource) -> Unit,
    onSelectCount: (Int?) -> Unit,
    onToggleAutoAdvance: (Boolean) -> Unit,
    onToggleAutoPlayTts: (Boolean) -> Unit,
    onOpenFilter: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onStart: () -> Unit
) {
    val multiplier = uiState.scriptMultiplier
    val effectiveSelectedCount = uiState.selectedQuestionCount?.takeIf {
        uiState.selectedPoolQuestionCount >= it
    }
    val filterSummary = buildFilterSummaryText(
        filter = uiState.studyFilter,
        includeCategoryAndRows = uiState.selectedSource == QuizSource.CURRENT_FILTER
    )
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // 1. Quiz Type
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.quiz_type_section),
                style = MaterialTheme.typography.titleMedium
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            QuizModeOptionCard(
                title = stringResource(R.string.quiz_type_kana_to_reading),
                description = stringResource(R.string.quiz_type_kana_to_reading_desc),
                icon = Icons.Rounded.Spellcheck,
                selected = uiState.selectedQuizType == QuizType.KANA_TO_READING,
                onClick = { onSelectType(QuizType.KANA_TO_READING) }
            )
            QuizModeOptionCard(
                title = stringResource(R.string.quiz_type_reading_to_kana),
                description = stringResource(R.string.quiz_type_reading_to_kana_desc),
                icon = Icons.Rounded.Translate,
                selected = uiState.selectedQuizType == QuizType.READING_TO_KANA,
                onClick = { onSelectType(QuizType.READING_TO_KANA) }
            )
            QuizModeOptionCard(
                title = stringResource(R.string.quiz_type_listening),
                description = stringResource(R.string.quiz_type_listening_desc),
                icon = Icons.Rounded.Headphones,
                selected = uiState.selectedQuizType == QuizType.LISTENING_TO_KANA,
                onClick = { onSelectType(QuizType.LISTENING_TO_KANA) }
            )
            }
        }

        if (uiState.selectedQuizType == QuizType.LISTENING_TO_KANA &&
            uiState.ttsStatus != TtsStatus.READY
        ) {
            val isInitializing = uiState.ttsStatus == TtsStatus.INITIALIZING
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = stringResource(
                                if (isInitializing) {
                                    R.string.quiz_listening_tts_initializing
                                } else {
                                    R.string.quiz_listening_tts_warning
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (!isInitializing) {
                        TextButton(
                            onClick = onOpenTtsSettings,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(text = stringResource(R.string.quiz_open_tts_settings))
                        }
                    }
                }
            }
        }

        // 2. Question Pool
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.quiz_source_section),
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = onOpenFilter) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.quiz_change_filter))
                }
            }
            if (filterSummary.isNotEmpty()) {
                Text(
                    text = filterSummary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenFilter)
                        .padding(horizontal = 2.dp, vertical = 4.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuizSourceOptionTile(
                    title = stringResource(R.string.quiz_source_current_short),
                    subtitle = stringResource(
                        R.string.quiz_source_question_count_format,
                        uiState.currentFilterCount * multiplier
                    ),
                    icon = Icons.Rounded.Tune,
                    iconTint = if (uiState.selectedSource == QuizSource.CURRENT_FILTER) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    selected = uiState.selectedSource == QuizSource.CURRENT_FILTER,
                    onClick = { onSelectSource(QuizSource.CURRENT_FILTER) },
                    modifier = Modifier.weight(1f)
                )
                QuizSourceOptionTile(
                    title = stringResource(R.string.review_weak),
                    subtitle = stringResource(
                        R.string.quiz_source_question_count_format,
                        uiState.weakCount * multiplier
                    ),
                    icon = Icons.Rounded.Flag,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    selected = uiState.selectedSource == QuizSource.WEAK_ONLY,
                    onClick = { onSelectSource(QuizSource.WEAK_ONLY) },
                    modifier = Modifier.weight(1f)
                )
                QuizSourceOptionTile(
                    title = stringResource(R.string.review_bookmarked),
                    subtitle = stringResource(
                        R.string.quiz_source_question_count_format,
                        uiState.bookmarkedCount * multiplier
                    ),
                    icon = Icons.Rounded.Star,
                    iconTint = BookmarkGold,
                    selected = uiState.selectedSource == QuizSource.BOOKMARKED_ONLY,
                    onClick = { onSelectSource(QuizSource.BOOKMARKED_ONLY) },
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = stringResource(R.string.quiz_weak_auto_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // 3. Question Count
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.quiz_count_section),
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(10, 20, 30, 50, null).forEach { count ->
                    val isEnabled = count == null || uiState.selectedPoolQuestionCount >= count
                    val isSelected = effectiveSelectedCount == count
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (isEnabled) 1f else 0.38f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = isEnabled) { onSelectCount(count) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = count?.toString() ?: stringResource(R.string.quiz_count_all),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4. Quiz behavior toggles
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.quiz_options_section),
                style = MaterialTheme.typography.titleMedium
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleAutoAdvance(!uiState.autoAdvanceOnCorrect) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.quiz_auto_next),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.quiz_auto_next_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.autoAdvanceOnCorrect,
                            onCheckedChange = onToggleAutoAdvance
                        )
                    }
                    if (uiState.selectedQuizType != QuizType.LISTENING_TO_KANA) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleAutoPlayTts(!uiState.autoPlayQuizTts) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.quiz_auto_tts),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.quiz_auto_tts_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.autoPlayQuizTts,
                                onCheckedChange = onToggleAutoPlayTts
                            )
                        }
                    }
                }
            }
        }

            Spacer(modifier = Modifier.height(4.dp))
        }

        // Sticky bottom CTA
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.isLoaded && uiState.selectedPoolCount == 0) {
                    val emptyPoolRes = when (uiState.selectedSource) {
                        QuizSource.CURRENT_FILTER -> R.string.empty_deck_filter
                        QuizSource.WEAK_ONLY -> R.string.quiz_empty_pool_weak
                        QuizSource.BOOKMARKED_ONLY -> R.string.quiz_empty_pool_bookmarked
                    }
                    Text(
                        text = stringResource(emptyPoolRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (uiState.isLoaded &&
                    uiState.selectedQuizType == QuizType.LISTENING_TO_KANA &&
                    uiState.ttsStatus != TtsStatus.READY
                ) {
                    Text(
                        text = stringResource(
                            if (uiState.ttsStatus == TtsStatus.INITIALIZING) {
                                R.string.quiz_listening_tts_initializing
                            } else {
                                R.string.settings_tts_status_unavailable
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.ttsStatus == TtsStatus.INITIALIZING) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }

                Button(
                    onClick = onStart,
                    enabled = uiState.canStartQuiz,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.effectiveQuestionCount > 0) {
                            stringResource(R.string.quiz_start_button_count, uiState.effectiveQuestionCount)
                        } else {
                            stringResource(R.string.quiz_start_button)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizSourceOptionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuizModeOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun buildFilterSummaryText(
    filter: StudyFilter,
    includeCategoryAndRows: Boolean
): String {
    val parts = buildList {
        if (filter.includeHiragana && filter.includeKatakana) {
            add("${stringResource(R.string.hiragana)}·${stringResource(R.string.katakana)}")
        } else if (filter.includeHiragana) {
            add(stringResource(R.string.hiragana))
        } else if (filter.includeKatakana) {
            add(stringResource(R.string.katakana))
        }
        if (includeCategoryAndRows) {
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
    return parts.joinToString(" · ")
}

@Composable
private fun QuizInProgressContent(
    question: QuizQuestion,
    progress: Float,
    selectedOptionIndex: Int?,
    isLastQuestion: Boolean,
    fontStyle: KanaFontStyle,
    onSelectOption: (Int) -> Unit,
    onSpeak: () -> Unit,
    onNext: () -> Unit
) {
    val isKorean = isKoreanLocale()
    val answered = selectedOptionIndex != null

    val promptCard: @Composable (Modifier, Boolean) -> Unit = { cardModifier, allowInternalScroll ->
        QuizPromptCard(
            question = question,
            answered = answered,
            isKorean = isKorean,
            fontStyle = fontStyle,
            onSpeak = onSpeak,
            allowInternalScroll = allowInternalScroll,
            modifier = cardModifier
        )
    }

    val controlsColumn: @Composable (Modifier) -> Unit = { controlsModifier ->
        Column(
            modifier = controlsModifier,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Flexible Feedback Slot (prevents clipping on long hints / large font)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                contentAlignment = Alignment.Center
            ) {
                if (answered) {
                    val selectedOpt = question.options.getOrNull(selectedOptionIndex)
                    val isCorrect = selectedOpt?.isCorrect == true
                    val answerSummary = "${question.target.textFor(question.script)} (${question.target.formattedReading(isKorean)})"

                    Surface(
                        color = if (isCorrect) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                                contentDescription = null,
                                tint = if (isCorrect) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                            Text(
                                text = if (isCorrect) {
                                    stringResource(R.string.quiz_correct)
                                } else {
                                    stringResource(R.string.quiz_wrong, answerSummary)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCorrect) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.quiz_select_answer_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 2x2 Options Grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                question.options.chunked(2).forEachIndexed { rowIdx, rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowOptions.forEachIndexed { colIdx, option ->
                            val optionIndex = rowIdx * 2 + colIdx
                            QuizOptionButton(
                                option = option,
                                quizType = question.quizType,
                                isSelected = selectedOptionIndex == optionIndex,
                                isAnswered = answered,
                                isKorean = isKorean,
                                fontStyle = fontStyle,
                                onClick = { onSelectOption(optionIndex) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Next Button Slot
            Button(
                onClick = onNext,
                enabled = answered,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = if (isLastQuestion) {
                        Icons.Rounded.Assessment
                    } else {
                        Icons.AutoMirrored.Rounded.ArrowForward
                    },
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (isLastQuestion) R.string.quiz_finish else R.string.quiz_next_question
                    ),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 18.dp)
    ) {
        val isLandscape = maxWidth > maxHeight
        val isCompactHeight = !isLandscape && maxHeight < 580.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    promptCard(
                        Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        true
                    )
                    controlsColumn(
                        Modifier
                            .weight(1.05f)
                            .verticalScroll(rememberScrollState())
                    )
                }
            } else if (isCompactHeight) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    promptCard(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp),
                        false
                    )
                    controlsColumn(Modifier.fillMaxWidth())
                }
            } else {
                promptCard(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp)
                        .weight(1f),
                    true
                )
                controlsColumn(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun QuizPromptCard(
    question: QuizQuestion,
    answered: Boolean,
    isKorean: Boolean,
    fontStyle: KanaFontStyle,
    onSpeak: () -> Unit,
    allowInternalScroll: Boolean = true,
    modifier: Modifier = Modifier
) {
    val kanaFont = fontStyle.toFontFamily()
    val contentScrollModifier = if (allowInternalScroll) {
        Modifier.verticalScroll(rememberScrollState())
    } else {
        Modifier
    }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxH = if (maxHeight == Dp.Infinity) 180f else maxHeight.value
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            when (question.quizType) {
                QuizType.KANA_TO_READING -> {
                    val kanaText = question.target.textFor(question.script)
                    val baseSize = if (kanaText.length > 1) 76f else 104f
                    val adaptiveSize = (maxH * 0.45f / fontScale).coerceIn(28f, baseSize).sp
                    Column(
                        modifier = contentScrollModifier,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = kanaText,
                            fontFamily = kanaFont,
                            fontSize = adaptiveSize,
                            lineHeight = adaptiveSize * 1.1f,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (answered) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FilledTonalIconButton(onClick = onSpeak) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_speak)
                                )
                            }
                        }
                    }
                }

                QuizType.READING_TO_KANA -> {
                    val readingSize = (maxH * 0.28f / fontScale).coerceIn(22f, 48f).sp
                    Column(
                        modifier = contentScrollModifier,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isKorean) question.target.koreanReading else question.target.romaji,
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = readingSize),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isKorean) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "[ ${question.target.romaji} ]",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        question.target.disambiguationHint(isKorean)?.let { hint ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (answered) {
                            Spacer(modifier = Modifier.height(12.dp))
                            FilledTonalIconButton(onClick = onSpeak) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_speak)
                                )
                            }
                        }
                    }
                }

                QuizType.LISTENING_TO_KANA -> {
                    if (answered) {
                        val kanaText = question.target.textFor(question.script)
                        val baseSize = if (kanaText.length > 1) 64f else 84f
                        val adaptiveSize = (maxH * 0.36f / fontScale).coerceIn(24f, baseSize).sp
                        Column(
                            modifier = contentScrollModifier,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = kanaText,
                                fontFamily = kanaFont,
                                fontSize = adaptiveSize,
                                lineHeight = adaptiveSize * 1.1f,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = question.target.formattedReading(isKorean),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FilledTonalIconButton(onClick = onSpeak) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_speak)
                                )
                            }
                        }
                    } else {
                        val circleSize = (maxH * 0.48f).coerceIn(68f, 104f).dp
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                onClick = onSpeak,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(circleSize)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = stringResource(R.string.cd_speak),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(circleSize * 0.46f)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.quiz_tap_to_listen),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizOptionButton(
    option: QuizOption,
    quizType: QuizType,
    isSelected: Boolean,
    isAnswered: Boolean,
    isKorean: Boolean,
    fontStyle: KanaFontStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor: Color
    val borderColor: Color
    val contentColor: Color

    when {
        isAnswered && option.isCorrect -> {
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
            borderColor = MaterialTheme.colorScheme.tertiary
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        }

        isAnswered && isSelected && !option.isCorrect -> {
            containerColor = MaterialTheme.colorScheme.errorContainer
            borderColor = MaterialTheme.colorScheme.error
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        }

        else -> {
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            borderColor = MaterialTheme.colorScheme.outlineVariant
            contentColor = MaterialTheme.colorScheme.onSurface
        }
    }

    val isReadingOption = quizType == QuizType.KANA_TO_READING
    val mainText = if (isReadingOption) {
        if (isKorean) option.character.koreanReading else option.character.romaji
    } else {
        option.character.textFor(option.script)
    }
    val subText = when {
        isAnswered && isReadingOption -> {
            if (isKorean) {
                "${option.character.romaji} · ${option.character.textFor(option.script)}"
            } else {
                option.character.textFor(option.script)
            }
        }
        isAnswered && !isReadingOption -> option.character.formattedReading(isKorean)
        isReadingOption && isKorean -> option.character.romaji
        else -> null
    }

    Surface(
        onClick = onClick,
        enabled = !isAnswered,
        modifier = modifier.heightIn(min = 78.dp),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (isAnswered && (option.isCorrect || isSelected)) 2.dp else 1.dp, borderColor)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (isAnswered && (option.isCorrect || isSelected)) {
                Icon(
                    imageVector = if (option.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                    contentDescription = null,
                    tint = if (option.isCorrect) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(18.dp)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = mainText,
                    fontFamily = if (isReadingOption) MaterialTheme.typography.titleLarge.fontFamily else fontStyle.toFontFamily(),
                    fontSize = when {
                        isReadingOption -> 22.sp
                        mainText.length > 1 -> 26.sp
                        else -> 32.sp
                    },
                    fontWeight = if (isReadingOption) FontWeight.SemiBold else FontWeight.Normal,
                    color = contentColor,
                    textAlign = TextAlign.Center
                )
                if (subText != null) {
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizResultContent(
    uiState: QuizUiState,
    onSpeakCharacter: (KanaCharacter) -> Unit,
    onToggleWeak: (Int) -> Unit,
    onToggleBookmark: (Int) -> Unit,
    onRetryMissed: () -> Unit,
    onReviewMissedInFlashcards: () -> Unit,
    onNewQuiz: () -> Unit
) {
    val isKorean = isKoreanLocale()
    val kanaFont = uiState.fontStyle.toFontFamily()

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${uiState.accuracyPercent}%",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(
                            R.string.quiz_result_score,
                            uiState.correctAnswersCount,
                            uiState.questions.size
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (uiState.missedTargets.isEmpty()) {
                        Text(
                            text = stringResource(R.string.quiz_result_perfect),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            if (uiState.missedTargets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.quiz_result_missed_title, uiState.missedTargets.size),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.quiz_result_missed_weak_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.missedTargets.forEach { target ->
                        val character = target.character
                        val progress = uiState.progressMap[character.id]
                        val isWeak = progress?.needsReview == true
                        val isBookmarked = progress?.isBookmarked == true
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = character.textFor(target.script),
                                        fontFamily = kanaFont,
                                        fontSize = 24.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = character.formattedReading(isKorean),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onSpeakCharacter(character) }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = stringResource(R.string.cd_speak),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onToggleWeak(character.id) }) {
                                        Icon(
                                            imageVector = if (isWeak) Icons.Rounded.Flag else Icons.Outlined.Flag,
                                            contentDescription = stringResource(R.string.cd_toggle_weak),
                                            tint = if (isWeak) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    IconButton(onClick = { onToggleBookmark(character.id) }) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                                            contentDescription = stringResource(R.string.cd_bookmark),
                                            tint = if (isBookmarked) BookmarkGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        // Sticky bottom CTA
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (uiState.missedTargets.isNotEmpty()) {
                    Button(
                        onClick = onRetryMissed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.quiz_retry_missed, uiState.missedTargets.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onReviewMissedInFlashcards,
                            enabled = uiState.weakCount > 0,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Style,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.quiz_review_missed_flashcards, uiState.weakCount),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onNewQuiz,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .height(48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.quiz_new_quiz),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onNewQuiz,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.quiz_new_quiz),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
