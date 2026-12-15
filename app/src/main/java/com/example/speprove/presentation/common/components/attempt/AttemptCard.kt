package com.example.speprove.presentation.common.components.attempt

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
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
    playbackErrorUrl: String?,
    detailState: UiRequestState = UiRequestState.Idle,
    onRetryDetail: () -> Unit = {},
    shape: Shape = RoundedCornerShape(5.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    showProcessingStatusInBandSlot: Boolean = false,
    detailHorizontalPadding: Dp = 10.dp,
    headerHorizontalPadding: Dp = 20.dp,
    header: (@Composable () -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        ),
        border = border
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {

            if (header != null) {
                Box(Modifier.fillMaxWidth().clickable(onClick = onClick)) { header() }
            } else {
                HeaderAttemptItem(
                    attempt = attempt,
                    isExpanded = isExpanded,
                    onClick = onClick,
                    showProcessingStatusInBandSlot = showProcessingStatusInBandSlot,
                    horizontalPadding = headerHorizontalPadding
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                when {
                    detailState == UiRequestState.Loading -> Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                    detailState is UiRequestState.Error -> Column(
                        modifier = Modifier.padding(horizontal = maxOf(12.dp, detailHorizontalPadding), vertical = 12.dp)
                    ) {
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
                            playbackErrorUrl = playbackErrorUrl,
                            horizontalPadding = detailHorizontalPadding
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}
