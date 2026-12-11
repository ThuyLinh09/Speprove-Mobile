package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun SuggestionCard(
    suggestion: VocabularySuggestion,
    onPlayAudio: () -> Unit,
    modifier: Modifier = Modifier,
    audioRequestState: UiRequestState = UiRequestState.Idle,
    audioPlayerState: AudioPlayerState = AudioPlayerState(),
    onRetryAudio: () -> Unit = {}
) {
    val isCurrentAudio = !suggestion.audioUrl.isNullOrBlank() && suggestion.audioUrl == audioPlayerState.url
    val isAudioLoading = audioRequestState == UiRequestState.Loading || (isCurrentAudio && audioPlayerState.isLoading)
    val requestError = audioRequestState as? UiRequestState.Error
    val playbackFailed = isCurrentAudio && audioPlayerState.error
    val hasAudioError = requestError != null || playbackFailed
    val levelColor = when (suggestion.level) {
        VocabularySuggestionLevel.BASIC -> Color(0xFF3B82B6)
        VocabularySuggestionLevel.INTERMEDIATE -> Color(0xFF3F9D8A)
        VocabularySuggestionLevel.ADVANCED -> Color(0xFF8066B3)
    }

    Card(
        modifier = modifier
            .dropShadow(
                shape = RoundedCornerShape(24.dp),
                shadow = Shadow(
                    radius = 18.dp,
                    spread = 4.dp,
                    color = levelColor.copy(alpha = 0.25f),
                )
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            4.dp,
            levelColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = suggestion.text,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (isAudioLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    IconButton(
                        onClick = if (hasAudioError && suggestion.audioUrl.isNullOrBlank()) onRetryAudio else onPlayAudio,
                        enabled = hasAudioError || (!suggestion.audioUrl.isNullOrBlank() && !(isCurrentAudio && audioPlayerState.isPlaying))
                    ) {
                        Icon(
                            imageVector = if (hasAudioError) Icons.Rounded.Refresh else Icons.Rounded.VolumeUp,
                            contentDescription = if (hasAudioError) stringResource(R.string.retry) else "Phát âm",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (hasAudioError) {
                Text(
                    text = if (requestError != null) {
                        stringResource(ErrorMessageProvider.get(requestError.exception))
                    } else {
                        stringResource(R.string.practice_audio_playback_error)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = levelColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = suggestion.type.value,
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 5.dp
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = levelColor
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = suggestion.meaning,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "“${suggestion.example}”",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontStyle = FontStyle.Italic
            )
        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun SuggestionCardPreview(){
    val suggestion = VocabularySuggestion(
        "1",
        "123",
        "document",
        VocabularySuggestionKind.WORD,
        "tài liệu",
        "Ví dụ",
        VocabularySuggestionLevel.BASIC
    )
    SpeproveTheme() {
        SuggestionCard(
            suggestion,
            {}
        )
    }
}

@Composable
fun RestartCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.RestartAlt,
                contentDescription = "Xem lại"
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Xem lại",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
