package com.example.speprove.presentation.screens.practice.suggestion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.presentation.common.UiRequestState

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
