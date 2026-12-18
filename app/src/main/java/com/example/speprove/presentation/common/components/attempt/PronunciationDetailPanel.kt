package com.example.speprove.presentation.common.components.attempt

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.domain.models.attempt.AttemptPhonemeAssessment
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.domain.models.attempt.IssueSeverity
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun PronunciationDetailPanel(
    assessment: AttemptWordAssessment,
    onDismiss: () -> Unit,
    onPlayExpectedAudio: () -> Unit,
    onPlaySpokenAudio: (Double, Double) -> Unit,
    expectedAudioState: UiRequestState = UiRequestState.Idle,
    spokenAudioState: UiRequestState = UiRequestState.Idle,
    expectedAudioUrl: String? = null,
    audioPlayerState: AudioPlayerState = AudioPlayerState(),
    onRetryExpectedAudio: () -> Unit = {},
    canPlaySpokenAudio: Boolean = true
) {
    val isExpectedAudio = expectedAudioUrl != null && audioPlayerState.url == expectedAudioUrl
    val expectedError = expectedAudioState as? UiRequestState.Error
    val expectedPlaybackError = isExpectedAudio && audioPlayerState.error
    val spokenError = spokenAudioState as? UiRequestState.Error
    val spokenPlaybackError = !isExpectedAudio && audioPlayerState.error
    val startTime = assessment.startTime
    val endTime = assessment.endTime
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                onDismiss()
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(
                        topStart = 24.dp,
                        topEnd = 24.dp
                    )
                )
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    // Prevent dismiss when clicking panel
                },
            shape = RoundedCornerShape(
                topStart = 24.dp,
                topEnd = 24.dp
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = 10.dp,
                        start = 10.dp,
                        end = 10.dp,
                        bottom = 24.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            MaterialTheme.colorScheme.outlineVariant
                        )
                )

                PronunciationPanelHeader(
                    assessment = assessment
                )

                PronunciationIpaRow(
                    label = stringResource(R.string.pronunciation_expected) + " ",
                    value = assessment.expectedIpa ?: "—",
                    onPlay = {
                        if (expectedError != null || expectedPlaybackError) onRetryExpectedAudio()
                        else onPlayExpectedAudio()
                    },
                    isLoading = expectedAudioState == UiRequestState.Loading || (isExpectedAudio && audioPlayerState.isLoading),
                    enabled = expectedError != null || expectedPlaybackError ||
                        (expectedAudioState == UiRequestState.Success && !(isExpectedAudio && audioPlayerState.isPlaying)),
                    isError = expectedError != null || expectedPlaybackError
                )
                if (expectedError != null || expectedPlaybackError) {
                    Text(
                        text = if (expectedError != null) stringResource(ErrorMessageProvider.get(expectedError.exception))
                        else stringResource(R.string.practice_audio_playback_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                PronunciationIpaRow(
                    label = stringResource(R.string.pronunciation_spoken) + " ",
                    value = assessment.spokenIpa ?: "—",
                    onPlay = {
                        if (startTime != null && endTime != null) onPlaySpokenAudio(startTime, endTime)
                    },
                    isLoading = !isExpectedAudio && audioPlayerState.isLoading,
                    enabled = canPlaySpokenAudio && startTime != null && endTime != null && startTime >= 0 && endTime > startTime &&
                        !(!isExpectedAudio && audioPlayerState.isPlaying),
                    isError = spokenError != null || spokenPlaybackError
                )
                if (spokenError != null || spokenPlaybackError) {
                    Text(
                        text = if (spokenError != null) stringResource(ErrorMessageProvider.get(spokenError.exception))
                        else stringResource(R.string.practice_audio_playback_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun PronunciationPanelHeader(
    assessment: AttemptWordAssessment
) {
    val accuracy = assessment.accuracyScore

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = assessment.word,
            style = MaterialTheme.typography.titleLarge
        )

        val colors = MaterialTheme.extendedColors
        val (accuracyBackground, accuracyColor) = when (accuracy.pronunciationSeverity()) {
            IssueSeverity.MAJOR -> colors.issueMajorBackground to colors.issueMajorText
            IssueSeverity.MINOR -> colors.issueMinorBackground to colors.issueMinorText
            null -> Color.Transparent to MaterialTheme.colorScheme.primary
        }
        Surface(
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = accuracyBackground
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = accuracy?.toString()?.removeSuffix(".0") ?: "-",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accuracyColor
                )
            }
        }
    }
}

@Composable
private fun PronunciationIpaRow(
    label: String,
    value: String,
    onPlay: () -> Unit,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    isError: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 8.dp,
                    vertical = 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                modifier = Modifier.weight(1f),
                text = value,
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedButton(
                onClick = onPlay,
                enabled = enabled && !isLoading,
                modifier = Modifier.size(40.dp),
                contentPadding = PaddingValues(0.dp),
                shape = CircleShape
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = if (isError) Icons.Default.Refresh else Icons.Default.VolumeUp,
                        contentDescription = if (isError) stringResource(R.string.retry) else label
                    )
                }
            }
        }
    }
}

@Preview(name = "Pronunciation details - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(
    name = "Pronunciation details - Dark",
    widthDp = 393,
    heightDp = 780,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PronunciationDetailPanelPreview() {
    SpeproveTheme {
        PronunciationDetailPanel(
            assessment = AttemptWordAssessment(
                wordIndex = 3,
                word = "enjoy",
                accuracyScore = 72.0,
                errorType = "Mispronunciation",
                startTime = 2.14,
                endTime = 2.58,
                punctuationAfter = null,
                expectedIpa = "/ɪnˈdʒɔɪ/",
                spokenIpa = "/ɪnˈdʒaɪ/",
                phonemes = listOf(
                    AttemptPhonemeAssessment(
                        phoneme = "ɪ",
                        expectedIpa = "ɪ",
                        spokenIpa = "ɪ",
                        accuracyScore = 96.0
                    ),
                    AttemptPhonemeAssessment(
                        phoneme = "dʒ",
                        expectedIpa = "dʒ",
                        spokenIpa = "dʒ",
                        accuracyScore = 91.0
                    ),
                    AttemptPhonemeAssessment(
                        phoneme = "ɔɪ",
                        expectedIpa = "ɔɪ",
                        spokenIpa = "aɪ",
                        accuracyScore = 61.0
                    )
                )
            ),
            onDismiss = {},
            {},
            onPlaySpokenAudio = { _, _ -> },
        )
    }
}
