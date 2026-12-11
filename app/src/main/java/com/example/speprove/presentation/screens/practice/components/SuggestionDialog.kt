package com.example.speprove.presentation.screens.practice.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.presentation.common.UiRequestState
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun SuggestionDialog(
    suggestions: List<VocabularySuggestion>,
    onDismiss: () -> Unit,
    onPlayAudio: (VocabularySuggestion) -> Unit,
    onGetNextAudio: (Int) -> Unit,
    audioStates: Map<String, UiRequestState> = emptyMap(),
    audioPlayerState: AudioPlayerState = AudioPlayerState()
) {
    Box(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(0.5f)),
        contentAlignment = Alignment.Center

    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .aspectRatio(0.72f)
        ) {

            if (suggestions.isEmpty()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.practice_suggestions_empty))
                    }
                }
            } else {
                SuggestionCardDeck(
                    suggestions = suggestions,
                    onPlayAudio = onPlayAudio,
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
                    .offset(
                        y = (-6).dp
                    )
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
                IconButton(
                    onClick = onDismiss
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Đóng",
                        tint = MaterialTheme.colorScheme.onError
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionCardDeck(
    suggestions: List<VocabularySuggestion>,
    onPlayAudio: (VocabularySuggestion) -> Unit,
    modifier: Modifier = Modifier,
    onGetNextAudio: (Int) -> Unit,
    audioStates: Map<String, UiRequestState> = emptyMap(),
    audioPlayerState: AudioPlayerState = AudioPlayerState()
) {
    if (suggestions.isEmpty()) return

    var currentIndex by rememberSaveable(suggestions.map { it.id }) {
        mutableIntStateOf(0)
    }

    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }

    val currentSuggestion = suggestions.getOrNull(currentIndex)
        ?: return

    val nextIndex = currentIndex+1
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
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (isLastCard) {
            RestartCard(
                onClick = {
                    currentIndex = 0
                    scope.launch {
                        offsetX.snapTo(0f)
                    }
                },
                modifier = Modifier
                    .width(300.dp)
                    .height(360.dp)
                    .offset(y = 10.dp)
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
                suggestion = suggestions[currentIndex + 1],
                onPlayAudio = {},
                modifier = Modifier
                    .width(300.dp)
                    .height(360.dp)
                    .offset(y = 10.dp)

            )
        }

        SuggestionCard(
            suggestion = currentSuggestion,
            onPlayAudio = {
                onPlayAudio(currentSuggestion)
            },
            audioRequestState = audioStates[currentSuggestion.id] ?: UiRequestState.Idle,
            audioPlayerState = audioPlayerState,
            onRetryAudio = { onGetNextAudio(currentIndex) },
            modifier = Modifier
                .width(300.dp)
                .height(360.dp)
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
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()

                            scope.launch {
                                offsetX.snapTo(
                                    offsetX.value + dragAmount.x
                                )
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                val threshold =
                                    size.width * 0.35f

                                when {
                                    offsetX.value > threshold -> {
                                        offsetX.animateTo(
                                            targetValue = size.width * 1.5f,
                                            animationSpec = tween(250)
                                        )

                                        if (currentIndex < suggestions.lastIndex) {
                                            currentIndex++
                                            offsetX.snapTo(0f)
                                        }
                                    }

                                    offsetX.value < -threshold -> {
                                        offsetX.animateTo(
                                            targetValue = -size.width * 1.5f,
                                            animationSpec = tween(250)
                                        )

                                        if (currentIndex < suggestions.lastIndex) {
                                            currentIndex++
                                            offsetX.snapTo(0f)
                                        }
                                    }

                                    else -> {
                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring()
                                        )
                                    }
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
                modifier = Modifier.padding(
                    horizontal = 14.dp,
                    vertical = 7.dp
                ),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}
