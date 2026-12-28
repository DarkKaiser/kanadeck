package com.darkkaiser.kanadeck.ui.chart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.darkkaiser.kanadeck.R
import com.darkkaiser.kanadeck.data.catalog.KanaCatalog
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaItemWithProgress
import com.darkkaiser.kanadeck.data.model.KanaScript
import com.darkkaiser.kanadeck.ui.common.isKoreanLocale
import com.darkkaiser.kanadeck.ui.common.localizedChipLabel
import com.darkkaiser.kanadeck.ui.common.localizedName
import com.darkkaiser.kanadeck.ui.theme.BookmarkGold
import com.darkkaiser.kanadeck.ui.theme.toFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanaChartScreen(
    viewModel: KanaChartViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.chart_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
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

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Seion section (5 columns)
                item(key = "header_seion") {
                    ChartSectionHeader(
                        title = stringResource(R.string.category_seion),
                        columns = listOf("a", "i", "u", "e", "o")
                    )
                }
                items(
                    count = KanaCatalog.seionChartRowsOrder.size,
                    key = { "seion_${KanaCatalog.seionChartRowsOrder[it]}" }
                ) { idx ->
                    val rowKey = KanaCatalog.seionChartRowsOrder[idx]
                    val rowItems = uiState.seionByRow[rowKey].orEmpty()
                    KanaGridRow(
                        columnCount = 5,
                        items = rowItems,
                        script = uiState.selectedScript,
                        fontStyle = uiState.fontStyle,
                        onCellClick = viewModel::onCellClicked
                    )
                }

                // Dakuon & Handakuon section (5 columns)
                item(key = "header_dakuon") {
                    Spacer(modifier = Modifier.height(12.dp))
                    ChartSectionHeader(
                        title = stringResource(R.string.category_dakuon),
                        columns = listOf("a", "i", "u", "e", "o")
                    )
                }
                items(
                    count = KanaCatalog.dakuonChartRowsOrder.size,
                    key = { "dakuon_${KanaCatalog.dakuonChartRowsOrder[it]}" }
                ) { idx ->
                    val rowKey = KanaCatalog.dakuonChartRowsOrder[idx]
                    val rowItems = uiState.dakuonByRow[rowKey].orEmpty()
                    KanaGridRow(
                        columnCount = 5,
                        items = rowItems,
                        script = uiState.selectedScript,
                        fontStyle = uiState.fontStyle,
                        onCellClick = viewModel::onCellClicked
                    )
                }

                // Yoon section (3 columns)
                item(key = "header_yoon") {
                    Spacer(modifier = Modifier.height(12.dp))
                    ChartSectionHeader(
                        title = stringResource(R.string.category_yoon),
                        columns = listOf("ya", "yu", "yo")
                    )
                }
                items(
                    count = KanaCatalog.yoonChartRowsOrder.size,
                    key = { "yoon_${KanaCatalog.yoonChartRowsOrder[it]}" }
                ) { idx ->
                    val rowKey = KanaCatalog.yoonChartRowsOrder[idx]
                    val rowItems = uiState.yoonByRow[rowKey].orEmpty()
                    KanaGridRow(
                        columnCount = 3,
                        items = rowItems,
                        script = uiState.selectedScript,
                        fontStyle = uiState.fontStyle,
                        onCellClick = viewModel::onCellClicked
                    )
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

@Composable
private fun KanaGridRow(
    columnCount: Int,
    items: List<KanaItemWithProgress>,
    script: KanaScript,
    fontStyle: KanaFontStyle,
    onCellClick: (KanaItemWithProgress) -> Unit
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
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(70.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onCellClick(cellItem) },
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
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (cellItem.progress.needsReview) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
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
                                    .padding(4.dp)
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
                                maxLines = 1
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
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleWeak: () -> Unit,
    onDismiss: () -> Unit
) {
    val isKorean = isKoreanLocale()
    val kanaFont = fontStyle.toFontFamily()
    val character = item.character
    val progress = item.progress
    val hint = character.disambiguationHint(isKorean)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "${character.category.localizedName()} · ${character.row.localizedChipLabel()}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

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
                    Text(stringResource(R.string.review_bookmarked))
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
