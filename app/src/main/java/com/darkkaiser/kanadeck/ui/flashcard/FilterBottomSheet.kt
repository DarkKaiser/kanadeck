package com.darkkaiser.kanadeck.ui.flashcard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.darkkaiser.kanadeck.R
import com.darkkaiser.kanadeck.data.model.KanaRow
import com.darkkaiser.kanadeck.data.model.ReviewFilterMode
import com.darkkaiser.kanadeck.data.model.StudyFilter
import com.darkkaiser.kanadeck.ui.common.localizedChipLabel
import com.darkkaiser.kanadeck.ui.theme.BookmarkGold

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
    currentFilter: StudyFilter,
    bookmarkedCount: Int,
    weakCount: Int,
    previewCardCount: (StudyFilter) -> Int,
    onApply: (StudyFilter) -> Unit,
    onDismiss: () -> Unit,
    showReviewModeSection: Boolean = true,
    showCategoryAndRowSections: Boolean = true
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialDraft = if (showReviewModeSection) {
        currentFilter
    } else {
        currentFilter.copy(reviewFilterMode = ReviewFilterMode.ALL)
    }
    var draft by rememberSaveable(currentFilter, showReviewModeSection, stateSaver = StudyFilterSaver) {
        mutableStateOf(initialDraft)
    }
    val draftCardCount = previewCardCount(draft)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (showReviewModeSection) {
                            R.string.filter_sheet_title
                        } else {
                            R.string.filter_sheet_title_quiz
                        }
                    ),
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(
                    onClick = {
                        draft = if (showCategoryAndRowSections) {
                            StudyFilter()
                        } else {
                            currentFilter.copy(
                                includeHiragana = true,
                                includeKatakana = true,
                                reviewFilterMode = if (showReviewModeSection) {
                                    ReviewFilterMode.ALL
                                } else {
                                    draft.reviewFilterMode
                                }
                            )
                        }
                    }
                ) {
                    Text(text = stringResource(R.string.filter_reset_defaults))
                }
            }

            // 1. Script selection
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionLabel(stringResource(R.string.filter_section_script))
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = draft.includeHiragana,
                            onClick = { draft = draft.copy(includeHiragana = !draft.includeHiragana) },
                            label = { Text(stringResource(R.string.hiragana_native)) }
                        )
                        FilterChip(
                            selected = draft.includeKatakana,
                            onClick = { draft = draft.copy(includeKatakana = !draft.includeKatakana) },
                            label = { Text(stringResource(R.string.katakana_native)) }
                        )
                    }
                }
            }

            // 2. Review mode (shown in Flashcard study only; Quiz has its own Question Pool chips)
            if (showReviewModeSection) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel(stringResource(R.string.filter_section_review))
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = draft.reviewFilterMode == ReviewFilterMode.ALL,
                                onClick = { draft = draft.copy(reviewFilterMode = ReviewFilterMode.ALL) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                                    )
                                },
                                label = { Text(stringResource(R.string.review_all)) }
                            )
                            FilterChip(
                                selected = draft.reviewFilterMode == ReviewFilterMode.WEAK,
                                onClick = { draft = draft.copy(reviewFilterMode = ReviewFilterMode.WEAK) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                                    )
                                },
                                label = { Text("${stringResource(R.string.review_weak)} ($weakCount)") }
                            )
                            FilterChip(
                                selected = draft.reviewFilterMode == ReviewFilterMode.BOOKMARKED,
                                onClick = { draft = draft.copy(reviewFilterMode = ReviewFilterMode.BOOKMARKED) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = BookmarkGold,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                                    )
                                },
                                label = { Text("${stringResource(R.string.review_bookmarked)} ($bookmarkedCount)") }
                            )
                        }
                    }
                }
            }

            val hideCategoryAndRows = !showCategoryAndRowSections ||
                (showReviewModeSection && draft.reviewFilterMode != ReviewFilterMode.ALL)

            if (hideCategoryAndRows) {
                Text(
                    text = stringResource(R.string.filter_review_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 3. Categories
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel(stringResource(R.string.filter_section_category))
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = draft.includeSeion,
                                onClick = { draft = draft.copy(includeSeion = !draft.includeSeion) },
                                label = { Text(stringResource(R.string.category_seion)) }
                            )
                            FilterChip(
                                selected = draft.includeDakuonHandakuon,
                                onClick = { draft = draft.copy(includeDakuonHandakuon = !draft.includeDakuonHandakuon) },
                                label = { Text(stringResource(R.string.category_dakuon)) }
                            )
                            FilterChip(
                                selected = draft.includeYoon,
                                onClick = { draft = draft.copy(includeYoon = !draft.includeYoon) },
                                label = { Text(stringResource(R.string.category_yoon)) }
                            )
                        }
                    }
                }

                // 4. Rows
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel(stringResource(R.string.filter_section_rows))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { draft = draft.copy(selectedRows = KanaRow.entries.toSet()) }) {
                                Text(stringResource(R.string.select_all))
                            }
                            TextButton(onClick = { draft = draft.copy(selectedRows = emptySet()) }) {
                                Text(stringResource(R.string.clear_all))
                            }
                        }
                    }

                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            KanaRow.entries.forEach { row ->
                                val isSelected = row in draft.selectedRows
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        val updated = if (isSelected) {
                                            draft.selectedRows - row
                                        } else {
                                            draft.selectedRows + row
                                        }
                                        draft = draft.copy(selectedRows = updated)
                                    },
                                    label = { Text(row.localizedChipLabel()) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (draftCardCount == 0) {
                    val emptyReasonRes = when {
                        !draft.hasAnyScript -> R.string.filter_empty_no_script
                        showReviewModeSection && draft.reviewFilterMode == ReviewFilterMode.BOOKMARKED && bookmarkedCount == 0 ->
                            R.string.chart_empty_bookmarked
                        showReviewModeSection && draft.reviewFilterMode == ReviewFilterMode.WEAK && weakCount == 0 ->
                            R.string.chart_empty_weak
                        !draft.includeSeion && !draft.includeDakuonHandakuon && !draft.includeYoon ->
                            R.string.filter_empty_no_category
                        draft.selectedRows.isEmpty() ->
                            R.string.filter_empty_no_row
                        else -> R.string.filter_empty_preview
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(emptyReasonRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Button(
                        onClick = {
                            onApply(draft)
                            onDismiss()
                        },
                        enabled = draftCardCount > 0,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(
                                if (showReviewModeSection) {
                                    R.string.filter_apply_count
                                } else {
                                    R.string.filter_apply_count_questions
                                },
                                draftCardCount
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

private val StudyFilterSaver = listSaver<StudyFilter, Any>(
    save = { filter ->
        listOf(
            filter.includeHiragana,
            filter.includeKatakana,
            filter.includeSeion,
            filter.includeDakuonHandakuon,
            filter.includeYoon,
            filter.selectedRows.joinToString(",") { it.name },
            filter.reviewFilterMode.name
        )
    },
    restore = { saved ->
        val rawRows = saved[5] as String
        val selectedRows = if (rawRows.isBlank()) {
            emptySet()
        } else {
            rawRows.split(",").mapNotNull { name ->
                runCatching { KanaRow.valueOf(name) }.getOrNull()
            }.toSet()
        }
        StudyFilter(
            includeHiragana = saved[0] as Boolean,
            includeKatakana = saved[1] as Boolean,
            includeSeion = saved[2] as Boolean,
            includeDakuonHandakuon = saved[3] as Boolean,
            includeYoon = saved[4] as Boolean,
            selectedRows = selectedRows,
            reviewFilterMode = runCatching {
                ReviewFilterMode.valueOf(saved[6] as String)
            }.getOrDefault(ReviewFilterMode.ALL)
        )
    }
)
