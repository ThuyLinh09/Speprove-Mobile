package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.common.components.AudioPlayback
import com.example.speprove.presentation.screens.practice.AudioState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun DetailAttemptItem(
    attempt: Attempt,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit,

    audioPlayerState: AudioPlayerState,
    audioState: AudioState,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
) {
    var selectedTab by rememberSaveable(
        attempt.id
    ) {
        mutableStateOf(EvaluationTab.FLUENCY)
    }

    Column(
        modifier = Modifier.fillMaxWidth()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant
        )

        AudioPlayback(
            currentPosition = audioPlayerState.currentPosition,
            duration = audioPlayerState.duration,
            isPlaying = audioPlayerState.isPlaying,
            isLoading = audioPlayerState.isLoading,
            onAudioClick = onAudioClick,
            onSeekTo = onSeekTo,
            modifier = Modifier.fillMaxWidth()
        )

        EvaluationTabs(
            selectedTab = selectedTab,
            onTabSelected = {
                selectedTab = it
            }
        )

        EvaluationContent(
            attempt = attempt,
            selectedTab = selectedTab,
            onWordClick = onWordClick,
            onIssueClick = onIssueClick
        )
    }
}


@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun DetailAttemptItemPreview(){
//    val result = Attempt(
//        id = "attempt-001",
//        audioUrl = "https://example.com/audio/attempt-001.mp3",
//        isPublic = false,
//        analysisProfile = null,
//        transcriptPreview = """
//            I think learning English is important because it gives
//            people more opportunities to communicate with others.
//        """.trimIndent(),
//        scores = null,
//        analysisMeta = null,
//        createdAt = "2026-09-25T08:30:00Z",
//        updatedAt = "2026-09-25T08:35:00Z",
//        transcript = """
//            I think learning English is important because it gives
//            people more opportunities to communicate with others.
//        """.trimIndent(),
//        evaluation =
//    )
//    SpeproveTheme() {
//        DetailAttemptItem(result)
//    }
}
