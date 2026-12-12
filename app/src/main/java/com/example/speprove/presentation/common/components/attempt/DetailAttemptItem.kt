package com.example.speprove.presentation.common.components.attempt

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.common.components.audio.AudioPlayback

@Composable
fun DetailAttemptItem(
    attempt: Attempt,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit,

    audioPlayerState: AudioPlayerState,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    recordingPlayback: (@Composable (Attempt) -> Unit)? = null,
    useCompactEvaluationTabs: Boolean = false,
    horizontalPadding: Dp = 10.dp,
) {
    var selectedTab by rememberSaveable(
        attempt.id
    ) {
        mutableStateOf(EvaluationTab.FLUENCY)
    }

    Column(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant
        )

        if (recordingPlayback != null) {
            recordingPlayback(attempt)
        } else {
            AudioPlayback(
                currentPosition = audioPlayerState.currentPosition,
                duration = audioPlayerState.duration,
                isPlaying = audioPlayerState.isPlaying,
                isLoading = audioPlayerState.isLoading,
                onAudioClick = onAudioClick,
                onSeekTo = onSeekTo,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (useCompactEvaluationTabs) {
            CompactEvaluationTabs(selectedTab = selectedTab, onTabSelected = { selectedTab = it })
        } else {
            EvaluationTabs(selectedTab = selectedTab, onTabSelected = { selectedTab = it })
        }

        EvaluationContent(
            attempt = attempt,
            selectedTab = selectedTab,
            onWordClick = onWordClick,
            onIssueClick = onIssueClick
        )
    }
}

@Composable
private fun CompactEvaluationTabs(selectedTab: EvaluationTab, onTabSelected: (EvaluationTab) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EvaluationTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            Box(
                modifier = Modifier.weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .selectable(selected = selected, onClick = { onTabSelected(tab) }, role = Role.Tab)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(tab.titleRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
@Composable
private fun EvaluationTabs(
    selectedTab: EvaluationTab,
    onTabSelected: (EvaluationTab) -> Unit
) {
    val tabWidth = 88.dp
    val minSpacing = 4.dp
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth()
    ) {
        val totalTabWidth = tabWidth * EvaluationTab.entries.size
        val availableSpacing =
            (maxWidth - totalTabWidth) /
                    (EvaluationTab.entries.size - 1)

        val spacing = maxOf(
            minSpacing,
            availableSpacing
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {

            EvaluationTab.entries.forEach { tab ->

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            color = if (selectedTab == tab) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(0.3f)
                            }
                        )
                        .clickable {
                            onTabSelected(tab)
                        }
                        .width(tabWidth)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(tab.titleRes()),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selectedTab == tab) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }

}

private fun EvaluationTab.titleRes(): Int {
    return when (this) {
        EvaluationTab.FLUENCY -> R.string.fluency
        EvaluationTab.PRONUNCIATION -> R.string.pronunciation
        EvaluationTab.VOCABULARY -> R.string.vocabulary
        EvaluationTab.GRAMMAR -> R.string.grammar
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
