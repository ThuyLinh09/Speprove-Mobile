package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.screens.practiceHistory.PracticeHistoryUiState
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.components.attempt.AttemptCard

@Composable
fun PracticeHistoryBody(
    state: PracticeHistoryUiState,
    onAttemptItemClick: (String) -> Unit,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = 16.dp,
            vertical = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.attempts.isEmpty() && state.practiceHistoryState == UiRequestState.Loading) {
            items(3) {
                SkeletonCard(height = 130.dp, showLeading = false)
            }
        }
        items(
            items = state.attempts,
            key = { it.id }
        ) { result ->

            AttemptCard(
                attempt = result,
                detailAttempt = state.selectedAttempt,
                isExpanded = state.expandedId == result.id,
                onClick = {
                    onAttemptItemClick(result.id)
                },
                onWordClick = onWordClick,
                onIssueClick = onIssueClick,
                audioPlayerState = state.audioPlayerState,
                onAudioClick = onAudioClick,
                onSeekTo = onSeekTo
            )
        }
    }
}
