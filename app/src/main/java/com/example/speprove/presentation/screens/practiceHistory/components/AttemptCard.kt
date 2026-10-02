package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.screens.practice.AudioState

@Composable
fun AttemptCard(
    attempt: Attempt,
    detailAttempt: Attempt?,
    isExpanded: Boolean,
    onClick: () -> Unit,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit,

    audioPlayerState: AudioPlayerState,
    audioState: AudioState,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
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

            if (detailAttempt?.id == attempt.id) {
                AnimatedVisibility(
                    visible = isExpanded
                ) {
                    DetailAttemptItem(
                        attempt = detailAttempt,
                        onWordClick = onWordClick,
                        onIssueClick = onIssueClick,
                        audioPlayerState = audioPlayerState,
                        audioState = audioState,
                        onAudioClick = onAudioClick,
                        onSeekTo = onSeekTo
                    )
                }

            }
        }
    }
}