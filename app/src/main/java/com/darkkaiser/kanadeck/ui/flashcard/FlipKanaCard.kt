package com.darkkaiser.kanadeck.ui.flashcard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.StarOutline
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.darkkaiser.kanadeck.ui.theme.toFontFamily
import kotlin.math.roundToInt

@Composable
fun FlipKanaCard(
    card: FlashcardCard,
    progress: KanaProgress,
    isFlipped: Boolean,
    alwaysShowReading: Boolean,
    fontStyle: KanaFontStyle,
    onFlip: () -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit,
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "card_flip_rotation"
    )

    var dragOffsetX by remember(card.key) { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = tween(durationMillis = 120),
        label = "card_drag_offset"
    )

    val swipeThresholdPx = 110f * density
    val isBackVisible = rotation > 90f

    Box(
        modifier = modifier
            .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
            .pointerInput(card.key) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragOffsetX < -swipeThresholdPx -> onSwipeNext()
                            dragOffsetX > swipeThresholdPx -> onSwipePrevious()
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragOffsetX = (dragOffsetX + dragAmount).coerceIn(-220f * density, 220f * density)
                    }
                )
            }
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFlip
            )
    ) {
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
                    onSpeak = onSpeak,
                    onToggleBookmark = onToggleBookmark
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
                        onSpeak = onSpeak,
                        onToggleBookmark = onToggleBookmark
                    )
                }
            }
        }
    }
}

@Composable
private fun CardTopBar(
    script: KanaScript,
    isWeak: Boolean,
    isBookmarked: Boolean,
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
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
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            if (isWeak) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = stringResource(R.string.badge_weak),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onSpeak) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.cd_speak),
                    tint = MaterialTheme.colorScheme.primary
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

@Composable
private fun CardFrontContent(
    card: FlashcardCard,
    progress: KanaProgress,
    alwaysShowReading: Boolean,
    fontStyle: KanaFontStyle,
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val isKorean = isKoreanLocale()
    val kanaFont = fontStyle.toFontFamily()
    val displayText = card.displayText
    val fontSize = if (displayText.length > 1) 88.sp else 116.sp

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CardTopBar(
            script = card.script,
            isWeak = progress.needsReview,
            isBookmarked = progress.isBookmarked,
            onSpeak = onSpeak,
            onToggleBookmark = onToggleBookmark
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayText,
                    fontFamily = kanaFont,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.15f,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (alwaysShowReading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = card.character.formattedReading(isKorean),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.card_tap_to_flip),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.padding(bottom = 20.dp)
        )
    }
}

@Composable
private fun CardBackContent(
    card: FlashcardCard,
    progress: KanaProgress,
    fontStyle: KanaFontStyle,
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit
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
            onSpeak = onSpeak,
            onToggleBookmark = onToggleBookmark
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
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
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = character.hiragana,
                        fontFamily = kanaFont,
                        fontSize = if (character.hiragana.length > 1) 50.sp else 64.sp,
                        color = if (card.script == KanaScript.HIRAGANA) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                Spacer(modifier = Modifier.width(32.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.katakana),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = character.katakana,
                        fontFamily = kanaFont,
                        fontSize = if (character.katakana.length > 1) 50.sp else 64.sp,
                        color = if (card.script == KanaScript.KATAKANA) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(
                modifier = Modifier.width(120.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Spacer(modifier = Modifier.height(20.dp))

            if (isKorean) {
                Text(
                    text = character.koreanReading,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "[ ${character.romaji} ]",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = character.romaji,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (hint != null) {
                Spacer(modifier = Modifier.height(10.dp))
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

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "${character.category.localizedName()} · ${character.row.localizedChipLabel()}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            text = stringResource(R.string.card_tap_to_front),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.padding(bottom = 20.dp)
        )
    }
}
