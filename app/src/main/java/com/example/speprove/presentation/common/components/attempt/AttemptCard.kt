package com.example.speprove.presentation.common.components.attempt

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptWordAssessment

@Composable
fun AttemptCard(
    attempt: Attempt,
    detailAttempt: Attempt?,
    isExpanded: Boolean,
    onClick: () -> Unit,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit,

    audioPlayerState: AudioPlayerState,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    detailState: UiRequestState = UiRequestState.Idle,
    onRetryDetail: () -> Unit = {},
    recordingPlayback: (@Composable (Attempt) -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(5.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {

            HeaderAttemptItem(
                attempt = attempt,
                isExpanded = isExpanded,
                onClick = onClick
            )

            AnimatedVisibility(visible = isExpanded) {
                when {
                    detailState == UiRequestState.Loading -> Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                    detailState is UiRequestState.Error -> Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(ErrorMessageProvider.get(detailState.exception)),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(onClick = onRetryDetail) { Text(stringResource(R.string.retry)) }
                    }
                    detailAttempt?.id == attempt.id -> {
                        DetailAttemptItem(
                            attempt = detailAttempt,
                            onWordClick = onWordClick,
                            onIssueClick = onIssueClick,
                            audioPlayerState = audioPlayerState,
                            onAudioClick = onAudioClick,
                            onSeekTo = onSeekTo,
                            recordingPlayback = recordingPlayback
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}
