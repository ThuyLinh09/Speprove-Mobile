package com.example.speprove.presentation.screens.practice.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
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
import com.example.speprove.presentation.ui.theme.DialogShape
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun SuggestionCard(
    suggestion: VocabularySuggestion,
    onPlayAudio: (() -> Unit)?,
    modifier: Modifier = Modifier,
    audioRequestState: UiRequestState = UiRequestState.Idle,
    audioPlayerState: AudioPlayerState = AudioPlayerState(),
    onRetryAudio: () -> Unit = {}
) {
    val scrollState = key(suggestion.id) { rememberScrollState() }
    val isCurrentAudio = !suggestion.audioUrl.isNullOrBlank() && suggestion.audioUrl == audioPlayerState.url
    val isAudioLoading = audioRequestState == UiRequestState.Loading || (isCurrentAudio && audioPlayerState.isLoading)
    val requestError = audioRequestState as? UiRequestState.Error
    val playbackFailed = isCurrentAudio && audioPlayerState.error
    val hasAudioError = requestError != null || playbackFailed
    val cardShape = RoundedCornerShape(24.dp)
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.extendedColors
    val levelColor = when (suggestion.level) {
        VocabularySuggestionLevel.BASIC -> palette.accentBlue
        VocabularySuggestionLevel.INTERMEDIATE -> palette.accentIndigo
        VocabularySuggestionLevel.ADVANCED -> palette.accentViolet
    }
    val labelColor = if (colors.surfaceContainer.luminance() > 0.5f) {
        colors.onSurface.copy(alpha = 0.14f).compositeOver(levelColor)
    } else levelColor

    Card(
        modifier = modifier
            .dropShadow(
                shape = cardShape,
                shadow = Shadow(
                    radius = 18.dp,
                    spread = 4.dp,
                    color = levelColor.copy(alpha = 0.25f),
                )
            ),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = colors.surfaceContainer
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
                .verticalScroll(scrollState)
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
                    color = colors.onSurface
                )

                if (onPlayAudio == null) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = colors.primary
                        )
                    }
                } else if (isAudioLoading) {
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
                            imageVector = if (hasAudioError) Icons.Rounded.Refresh else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(if (hasAudioError) R.string.retry else R.string.pronunciation),
                            tint = colors.primary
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
                    color = colors.error
                )
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = levelColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = suggestion.type.value.replace('_', ' '),
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 5.dp
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = labelColor
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = suggestion.meaning,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(
                color = colors.outlineVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "“${suggestion.example}”",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                fontStyle = FontStyle.Italic
            )
        }
    }
}

@Preview(name = "Suggestion card - Light", widthDp = 340, heightDp = 460, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Suggestion card - Dark", widthDp = 340, heightDp = 460, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SuggestionCardPreview() {
    val suggestion = VocabularySuggestion(
        "1",
        "123",
        "document",
        VocabularySuggestionKind.WORD,
        "tài liệu",
        "I keep a copy of every important document.",
        VocabularySuggestionLevel.BASIC
    )
    SpeproveTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            SuggestionCard(suggestion, onPlayAudio = {}, modifier = Modifier.padding(16.dp))
        }
    }
}

@Composable
fun RestartCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = DialogShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.RestartAlt,
                contentDescription = null
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.practice_suggestion_restart),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
