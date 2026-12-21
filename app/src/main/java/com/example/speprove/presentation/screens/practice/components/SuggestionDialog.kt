package com.example.speprove.presentation.screens.practice.components

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.ui.theme.DialogShape
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.launch

@Composable
fun SuggestionDialog(
    suggestions: List<VocabularySuggestion>,
    onDismiss: () -> Unit,
    onPlayAudio: (VocabularySuggestion) -> Unit,
    onStopAudio: () -> Unit,
    onGetNextAudio: (Int) -> Unit,
    voiceLocale: String? = null,
    audioStates: Map<String, UiRequestState> = emptyMap(),
    audioPlayerState: AudioPlayerState = AudioPlayerState()
) {
    BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(0.5f))
                .clickable(interactionSource = null, indication = null, onClick = onDismiss)
        )
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            val compact = maxHeight < 540.dp
            if (suggestions.isNotEmpty()) {
                SuggestionSwipeHint(
                    modifier = Modifier.align(Alignment.TopCenter)
                        .padding(top = if (compact) 4.dp else 16.dp)
                        .fillMaxWidth(0.86f),
                    compact = compact
                )
            }

            Box(
                modifier = Modifier
                    .padding(vertical = if (compact) 56.dp else 96.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.94f)
                    .height(464.dp)
                    .clickable(interactionSource = null, indication = null, onClick = {})
            ) {
                if (suggestions.isEmpty()) {
                    Surface(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 32.dp).fillMaxSize(),
                        shape = DialogShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.practice_suggestions_empty),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    SuggestionCardDeck(
                        suggestions = suggestions,
                        voiceLocale = voiceLocale,
                        onPlayAudio = onPlayAudio,
                        onStopAudio = onStopAudio,
                        modifier = Modifier.fillMaxSize(),
                        onGetNextAudio = onGetNextAudio,
                        audioStates = audioStates,
                        audioPlayerState = audioPlayerState
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .align(Alignment.TopEnd)
                        .offset(y = (-6).dp)
                        .dropShadow(
                            shape = CircleShape,
                            shadow = Shadow(
                                radius = 12.dp,
                                spread = 2.dp,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
                            )
                        ),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = MaterialTheme.colorScheme.onError
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Empty suggestions - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "Empty suggestions - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EmptySuggestionsPreview() {
    SpeproveTheme {
        SuggestionDialog(
            suggestions = emptyList(),
            onDismiss = {},
            onPlayAudio = {},
            onStopAudio = {},
            onGetNextAudio = {}
        )
    }
}

@Composable
private fun SuggestionCardDeck(
    suggestions: List<VocabularySuggestion>,
    voiceLocale: String?,
    onPlayAudio: (VocabularySuggestion) -> Unit,
    onStopAudio: () -> Unit,
    modifier: Modifier = Modifier,
    onGetNextAudio: (Int) -> Unit,
    audioStates: Map<String, UiRequestState> = emptyMap(),
    audioPlayerState: AudioPlayerState = AudioPlayerState()
) {
    var currentIndex by rememberSaveable(suggestions.map { it.id }) {
        mutableIntStateOf(0)
    }

    val scope = rememberCoroutineScope()
    val stopAudio by rememberUpdatedState(onStopAudio)
    val offsetX = remember { Animatable(0f) }

    val currentSuggestion = suggestions.getOrNull(currentIndex)
        ?: return

    val nextIndex = currentIndex + 1
    LaunchedEffect(currentSuggestion.id) {
        onGetNextAudio(currentIndex)
    }
    LaunchedEffect(suggestions.getOrNull(nextIndex)?.id) {
        if (nextIndex < suggestions.size) {
            onGetNextAudio(nextIndex)
        }
    }

    val currentNumber = currentIndex + 1
    val totalNumber = suggestions.size
    val isLastCard = currentIndex == suggestions.lastIndex
    val cardModifier = Modifier.padding(horizontal = 16.dp, vertical = 32.dp).fillMaxSize()
    val backCardModifier = cardModifier.offset(y = 10.dp)
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (isLastCard) {
            RestartCard(
                onClick = {
                    stopAudio()
                    currentIndex = 0
                    scope.launch {
                        offsetX.snapTo(0f)
                    }
                },
                modifier = backCardModifier
                    .dropShadow(
                        shape = RoundedCornerShape(24.dp),
                        shadow = Shadow(
                            radius = 18.dp,
                            spread = 4.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        )
                    )
            )
        } else {
            SuggestionCard(
                suggestion = suggestions[nextIndex],
                voiceLocale = voiceLocale,
                onPlayAudio = null,
                modifier = backCardModifier
            )
        }

        SuggestionCard(
            suggestion = currentSuggestion,
            voiceLocale = voiceLocale,
            onPlayAudio = {
                onPlayAudio(currentSuggestion)
            },
            audioRequestState = audioStates[currentSuggestion.id] ?: UiRequestState.Idle,
            audioPlayerState = audioPlayerState,
            onRetryAudio = { onGetNextAudio(currentIndex) },
            modifier = cardModifier
                .offset {
                    IntOffset(
                        x = offsetX.value.roundToInt(),
                        y = 0
                    )
                }
                .graphicsLayer {
                    rotationZ = (offsetX.value / 30f)
                        .coerceIn(-12f, 12f)
                }
                .pointerInput(currentIndex) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()

                            scope.launch {
                                offsetX.snapTo(
                                    offsetX.value + dragAmount
                                )
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(targetValue = 0f, animationSpec = spring())
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                val dragOffset = offsetX.value
                                val threshold = size.width * 0.35f
                                if (abs(dragOffset) > threshold) {
                                    offsetX.animateTo(
                                        targetValue = dragOffset.sign * size.width * 1.5f,
                                        animationSpec = tween(250)
                                    )
                                    stopAudio()

                                    if (currentIndex < suggestions.lastIndex) {
                                        currentIndex++
                                        offsetX.snapTo(0f)
                                    }
                                } else {
                                    offsetX.animateTo(targetValue = 0f, animationSpec = spring())
                                }
                            }
                        }
                    )
                }
        )

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 6.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 8.dp
        ) {
            Text(
                text = "$currentNumber/$totalNumber",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
private fun SuggestionSwipeHint(modifier: Modifier, compact: Boolean) {
    val hintColor = MaterialTheme.extendedColors.suggestionOnScrim
    val arrowSize = if (compact) 44.dp else 64.dp
    val transition = rememberInfiniteTransition(label = "swipe hint")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "swipe arrows"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            modifier = Modifier.size(arrowSize).graphicsLayer {
                translationX = -3.dp.toPx() * progress
                alpha = 0.75f + 0.25f * progress
            },
            tint = hintColor
        )
        Text(
            text = stringResource(R.string.practice_suggestion_swipe),
            modifier = Modifier.weight(1f, fill = false),
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            color = hintColor,
            textAlign = TextAlign.Center
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(arrowSize).graphicsLayer {
                translationX = 3.dp.toPx() * progress
                alpha = 0.75f + 0.25f * progress
            },
            tint = hintColor
        )
    }
}
