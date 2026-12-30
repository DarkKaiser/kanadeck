package com.darkkaiser.kanadeck.ui.flashcard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darkkaiser.kanadeck.R
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.KanaProgress
import com.darkkaiser.kanadeck.data.model.KanaScript
import com.darkkaiser.kanadeck.domain.FlashcardCard
import com.darkkaiser.kanadeck.ui.common.isKoreanLocale
import com.darkkaiser.kanadeck.ui.common.localizedChipLabel
import com.darkkaiser.kanadeck.ui.common.localizedName
import com.darkkaiser.kanadeck.ui.theme.BookmarkGold
import com.darkkaiser.kanadeck.ui.theme.BookmarkGoldLabelLight
import com.darkkaiser.kanadeck.ui.theme.toFontFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun FlipKanaCard(
    card: FlashcardCard,
    progress: KanaProgress,
    isFlipped: Boolean,
    alwaysShowReading: Boolean,
    fontStyle: KanaFontStyle,
    canSwipePrevious: Boolean,
    isLastCard: Boolean = false,
    vibrateOnSwipe: Boolean = true,
    onFlip: () -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit,
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleWeak: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val densityValue = density.density
    val hapticFeedback = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val rotationState = animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "card_flip_rotation"
    )

    val dragOffsetAnimatable = remember(card.key) { Animatable(0f) }
    var activeDragOffset by remember(card.key) { mutableFloatStateOf(0f) }
    var isDragging by remember(card.key) { mutableStateOf(false) }
    var settleJob by remember(card.key) { mutableStateOf<Job?>(null) }
    var hasTriggeredSwipeHaptic by remember(card.key) { mutableStateOf(false) }

    val currentOnSwipeNext by rememberUpdatedState(onSwipeNext)
    val currentOnSwipePrevious by rememberUpdatedState(onSwipePrevious)
    val currentCanSwipePrevious by rememberUpdatedState(canSwipePrevious)
    val currentVibrateOnSwipe by rememberUpdatedState(vibrateOnSwipe)

    val swipeThresholdPx = with(density) { 96.dp.toPx() }
    val minFlingDistancePx = with(density) { 36.dp.toPx() }
    val flingVelocityPx = with(density) { 800.dp.toPx() }
    val hintAppearPx = with(density) { 24.dp.toPx() }
    val maxDragPx = with(density) { 220.dp.toPx() }
    val maxRightDragPx = if (canSwipePrevious) maxDragPx else with(density) { 36.dp.toPx() }
    val currentMaxRightDragPx by rememberUpdatedState(maxRightDragPx)

    val displayDragOffset by remember(card.key) {
        derivedStateOf { if (isDragging) activeDragOffset else dragOffsetAnimatable.value }
    }

    val isBackVisible by remember {
        derivedStateOf { rotationState.value > 90f }
    }
    val reachedSwipeThreshold by remember(canSwipePrevious, swipeThresholdPx) {
        derivedStateOf {
            val offsetX = displayDragOffset
            offsetX < -swipeThresholdPx || (canSwipePrevious && offsetX > swipeThresholdPx)
        }
    }
    val showNextHint by remember(hintAppearPx) {
        derivedStateOf { displayDragOffset < -hintAppearPx }
    }
    val showPrevHint by remember(canSwipePrevious, hintAppearPx) {
        derivedStateOf { canSwipePrevious && displayDragOffset > hintAppearPx }
    }

    BoxWithConstraints(
        modifier = modifier
            .pointerInput(card.key) {
                val velocityTracker = VelocityTracker()
                var dragX = 0f
                try {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            settleJob?.cancel()
                            settleJob = null
                            velocityTracker.resetTracking()
                            hasTriggeredSwipeHaptic = false
                            dragX = if (isDragging) activeDragOffset else dragOffsetAnimatable.value
                            activeDragOffset = dragX
                            isDragging = true
                        },
                        onDragEnd = {
                            val velocityX = velocityTracker.calculateVelocity().x
                            val offset = dragX
                            val allowPrev = currentCanSwipePrevious
                            val shouldSwipeNext = offset < -swipeThresholdPx ||
                                (offset <= -minFlingDistancePx && velocityX <= -flingVelocityPx)
                            val shouldSwipePrev = allowPrev && (
                                offset > swipeThresholdPx ||
                                    (offset >= minFlingDistancePx && velocityX >= flingVelocityPx)
                                )
                            velocityTracker.resetTracking()
                            hasTriggeredSwipeHaptic = false
                            when {
                                shouldSwipeNext -> currentOnSwipeNext()
                                shouldSwipePrev -> currentOnSwipePrevious()
                            }
                            val releaseOffset = dragX
                            dragX = 0f
                            settleJob = coroutineScope.launch {
                                dragOffsetAnimatable.snapTo(releaseOffset)
                                isDragging = false
                                activeDragOffset = 0f
                                dragOffsetAnimatable.animateTo(0f, tween(durationMillis = 160))
                            }
                        },
                        onDragCancel = {
                            velocityTracker.resetTracking()
                            hasTriggeredSwipeHaptic = false
                            val releaseOffset = dragX
                            dragX = 0f
                            settleJob = coroutineScope.launch {
                                dragOffsetAnimatable.snapTo(releaseOffset)
                                isDragging = false
                                activeDragOffset = 0f
                                dragOffsetAnimatable.animateTo(0f, tween(durationMillis = 160))
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val allowPrev = currentCanSwipePrevious
                            val effectiveDelta = if (!allowPrev && dragAmount > 0f && dragX >= 0f) {
                                dragAmount * 0.2f
                            } else {
                                dragAmount
                            }
                            val target = (dragX + effectiveDelta).coerceIn(-maxDragPx, currentMaxRightDragPx)
                            dragX = target
                            val nowReachedThreshold = target < -swipeThresholdPx ||
                                (allowPrev && target > swipeThresholdPx)
                            if (nowReachedThreshold && !hasTriggeredSwipeHaptic) {
                                hasTriggeredSwipeHaptic = true
                                if (currentVibrateOnSwipe) {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            } else if (!nowReachedThreshold) {
                                hasTriggeredSwipeHaptic = false
                            }
                            activeDragOffset = target
                        }
                    )
                } finally {
                    isDragging = false
                    activeDragOffset = 0f
                    hasTriggeredSwipeHaptic = false
                }
            }
            .offset { IntOffset(displayDragOffset.roundToInt(), 0) }
            .graphicsLayer {
                val dragProgress = (displayDragOffset / swipeThresholdPx).coerceIn(-1f, 1f)
                rotationY = rotationState.value
                rotationZ = dragProgress * 4f
                cameraDistance = 14f * densityValue
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFlip
            )
    ) {
        val isCompactHeight = maxHeight < 280.dp
        val isTightHeight = !isCompactHeight && maxHeight < 470.dp

        Card(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (isBackVisible) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            if (!isBackVisible) {
                CardFrontContent(
                    card = card,
                    progress = progress,
                    alwaysShowReading = alwaysShowReading,
                    fontStyle = fontStyle,
                    isCompactHeight = isCompactHeight,
                    onSpeak = onSpeak,
                    onToggleBookmark = onToggleBookmark,
                    onToggleWeak = onToggleWeak
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                ) {
                    CardBackContent(
                        card = card,
                        progress = progress,
                        fontStyle = fontStyle,
                        isCompactHeight = isCompactHeight,
                        isTightHeight = isTightHeight,
                        onSpeak = onSpeak,
                        onToggleBookmark = onToggleBookmark,
                        onToggleWeak = onToggleWeak
                    )
                }
            }
        }

        if (showNextHint || showPrevHint) {
            val isNext = showNextHint
            val badgeContainer = if (reachedSwipeThreshold) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
            }
            val badgeContent = if (reachedSwipeThreshold) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val badgeIcon = when {
                !isNext -> Icons.AutoMirrored.Rounded.ArrowBack
                isLastCard -> Icons.Rounded.Refresh
                else -> Icons.AutoMirrored.Rounded.ArrowForward
            }
            val badgeText = when {
                !isNext -> stringResource(R.string.flashcard_swipe_prev_hint)
                isLastCard -> stringResource(R.string.flashcard_swipe_reshuffle_hint)
                else -> stringResource(R.string.flashcard_swipe_next_hint)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (isBackVisible) rotationY = 180f
                    }
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Surface(
                    color = badgeContainer,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.align(if (isNext) Alignment.TopEnd else Alignment.TopStart)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isNext) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = badgeContent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeContent,
                            maxLines = 1
                        )
                        if (isNext) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = badgeContent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardTopBar(
    script: KanaScript,
    isWeak: Boolean,
    isBookmarked: Boolean = false,
    isCompact: Boolean = false,
    isTight: Boolean = false,
    onSpeak: (() -> Unit)? = null,
    onToggleBookmark: (() -> Unit)? = null,
    onToggleWeak: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isCompact) 14.dp else 20.dp,
                end = if (isCompact) 6.dp else 20.dp,
                top = when {
                    isCompact -> 4.dp
                    isTight -> 10.dp
                    else -> 14.dp
                },
                bottom = when {
                    isCompact -> 0.dp
                    isTight -> 4.dp
                    else -> 14.dp
                }
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = stringResource(
                        if (script == KanaScript.HIRAGANA) R.string.hiragana else R.string.katakana
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            if (isWeak && !isCompact) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = stringResource(R.string.badge_weak),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (isCompact && onSpeak != null && onToggleWeak != null && onToggleBookmark != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.cd_speak),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onToggleWeak) {
                    Icon(
                        imageVector = if (isWeak) Icons.Rounded.Flag else Icons.Outlined.Flag,
                        contentDescription = stringResource(R.string.cd_toggle_weak),
                        tint = if (isWeak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleBookmark) {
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

@Composable
private fun CardBottomActionBar(
    isWeak: Boolean,
    isBookmarked: Boolean,
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleWeak: () -> Unit
) {
    val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val bookmarkLabelColor = if (isBookmarked) {
        if (isLightTheme) BookmarkGoldLabelLight else BookmarkGold
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CardActionItem(
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = stringResource(R.string.cd_speak),
            label = stringResource(R.string.flashcard_action_speak),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = onSpeak
        )
        CardActionItem(
            icon = if (isWeak) Icons.Rounded.Flag else Icons.Outlined.Flag,
            contentDescription = stringResource(R.string.cd_toggle_weak),
            label = stringResource(
                if (isWeak) R.string.flashcard_action_weak_active else R.string.flashcard_action_weak
            ),
            containerColor = if (isWeak) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            iconTint = if (isWeak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            labelColor = if (isWeak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = onToggleWeak
        )
        CardActionItem(
            icon = if (isBookmarked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
            contentDescription = stringResource(R.string.cd_bookmark),
            label = stringResource(
                if (isBookmarked) R.string.flashcard_action_bookmarked else R.string.flashcard_action_bookmark
            ),
            containerColor = if (isBookmarked) {
                BookmarkGold.copy(alpha = 0.16f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            iconTint = if (isBookmarked) BookmarkGold else MaterialTheme.colorScheme.onSurfaceVariant,
            labelColor = bookmarkLabelColor,
            onClick = onToggleBookmark
        )
    }
}

@Composable
private fun CardActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    labelColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Surface(
            color = containerColor,
            shape = CircleShape,
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun CardFrontContent(
    card: FlashcardCard,
    progress: KanaProgress,
    alwaysShowReading: Boolean,
    fontStyle: KanaFontStyle,
    isCompactHeight: Boolean,
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleWeak: () -> Unit
) {
    val isKorean = isKoreanLocale()
    val kanaFont = fontStyle.toFontFamily()
    val displayText = card.displayText
    val baseFontSize = when {
        isCompactHeight && displayText.length > 1 -> 64f
        isCompactHeight -> 84f
        displayText.length > 1 -> 88f
        else -> 116f
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CardTopBar(
            script = card.script,
            isWeak = progress.needsReview,
            isBookmarked = progress.isBookmarked,
            isCompact = isCompactHeight,
            onSpeak = onSpeak,
            onToggleBookmark = onToggleBookmark,
            onToggleWeak = onToggleWeak
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = if (isCompactHeight) 16.dp else 24.dp),
            contentAlignment = Alignment.Center
        ) {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val fontScaleFactor = when {
                isCompactHeight && alwaysShowReading -> 0.46f
                isCompactHeight -> 0.68f
                alwaysShowReading -> 0.42f
                else -> 0.56f
            }
            val adaptiveFontSize = (maxHeight.value * fontScaleFactor / fontScale)
                .coerceIn(32f, baseFontSize)
                .sp

            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = if (isCompactHeight) 8.dp else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = displayText,
                    fontFamily = kanaFont,
                    fontSize = adaptiveFontSize,
                    lineHeight = adaptiveFontSize * 1.12f,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (alwaysShowReading) {
                    Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 14.dp))
                    Text(
                        text = card.character.formattedReading(isKorean),
                        style = if (isCompactHeight) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.headlineMedium
                        },
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (!isCompactHeight) {
            CardBottomActionBar(
                isWeak = progress.needsReview,
                isBookmarked = progress.isBookmarked,
                onSpeak = onSpeak,
                onToggleBookmark = onToggleBookmark,
                onToggleWeak = onToggleWeak
            )

            Text(
                text = stringResource(R.string.card_tap_to_flip),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.padding(bottom = 14.dp)
            )
        }
    }
}

@Composable
private fun CardBackContent(
    card: FlashcardCard,
    progress: KanaProgress,
    fontStyle: KanaFontStyle,
    isCompactHeight: Boolean,
    isTightHeight: Boolean = false,
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleWeak: () -> Unit
) {
    val isKorean = isKoreanLocale()
    val kanaFont = fontStyle.toFontFamily()
    val character = card.character
    val hint = character.disambiguationHint(isKorean)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CardTopBar(
            script = card.script,
            isWeak = progress.needsReview,
            isBookmarked = progress.isBookmarked,
            isCompact = isCompactHeight,
            isTight = isTightHeight,
            onSpeak = onSpeak,
            onToggleBookmark = onToggleBookmark,
            onToggleWeak = onToggleWeak
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (isCompactHeight) 16.dp else 28.dp,
                    vertical = if (isCompactHeight || isTightHeight) 4.dp else 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.hiragana),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(if (isCompactHeight || isTightHeight) 2.dp else 4.dp))
                    Text(
                        text = character.hiragana,
                        fontFamily = kanaFont,
                        fontSize = when {
                            isCompactHeight && character.hiragana.length > 1 -> 34.sp
                            isCompactHeight -> 42.sp
                            isTightHeight && character.hiragana.length > 1 -> 42.sp
                            isTightHeight -> 52.sp
                            character.hiragana.length > 1 -> 50.sp
                            else -> 64.sp
                        },
                        color = if (card.script == KanaScript.HIRAGANA) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                Spacer(modifier = Modifier.width(if (isCompactHeight) 24.dp else 32.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.katakana),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(if (isCompactHeight || isTightHeight) 2.dp else 4.dp))
                    Text(
                        text = character.katakana,
                        fontFamily = kanaFont,
                        fontSize = when {
                            isCompactHeight && character.katakana.length > 1 -> 34.sp
                            isCompactHeight -> 42.sp
                            isTightHeight && character.katakana.length > 1 -> 42.sp
                            isTightHeight -> 52.sp
                            character.katakana.length > 1 -> 50.sp
                            else -> 64.sp
                        },
                        color = if (card.script == KanaScript.KATAKANA) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(
                    when {
                        isCompactHeight -> 8.dp
                        isTightHeight -> 10.dp
                        else -> 20.dp
                    }
                )
            )
            HorizontalDivider(
                modifier = Modifier.width(if (isCompactHeight) 96.dp else 120.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Spacer(
                modifier = Modifier.height(
                    when {
                        isCompactHeight -> 8.dp
                        isTightHeight -> 10.dp
                        else -> 20.dp
                    }
                )
            )

            if (isKorean) {
                if (isCompactHeight) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = character.koreanReading,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "[ ${character.romaji} ]",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Text(
                        text = character.koreanReading,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = if (isTightHeight) 34.sp else 40.sp,
                            lineHeight = if (isTightHeight) 40.sp else 48.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(if (isTightHeight) 2.dp else 4.dp))
                    Text(
                        text = "[ ${character.romaji} ]",
                        style = if (isTightHeight) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Text(
                    text = character.romaji,
                    style = if (isCompactHeight) {
                        MaterialTheme.typography.headlineMedium
                    } else {
                        MaterialTheme.typography.displayLarge.copy(
                            fontSize = if (isTightHeight) 36.sp else 42.sp,
                            lineHeight = if (isTightHeight) 42.sp else 50.sp
                        )
                    },
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (hint != null) {
                Spacer(modifier = Modifier.height(if (isCompactHeight || isTightHeight) 6.dp else 10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = if (isCompactHeight || isTightHeight) 4.dp else 6.dp
                        )
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(
                    when {
                        isCompactHeight -> 6.dp
                        isTightHeight -> 8.dp
                        else -> 16.dp
                    }
                )
            )
            Text(
                text = "${character.category.localizedName()} · ${character.row.localizedChipLabel()}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!isCompactHeight) {
            CardBottomActionBar(
                isWeak = progress.needsReview,
                isBookmarked = progress.isBookmarked,
                onSpeak = onSpeak,
                onToggleBookmark = onToggleBookmark,
                onToggleWeak = onToggleWeak
            )

            Text(
                text = stringResource(R.string.card_tap_to_front),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.padding(bottom = if (isTightHeight) 10.dp else 14.dp)
            )
        }
    }
}
