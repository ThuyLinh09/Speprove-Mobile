package com.example.speprove.presentation.common.components.attempt

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.AssessmentStage
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.models.attempt.StageStatus
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.common.components.audio.HistoryRecordingPlayback
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun DetailAttemptItem(
    attempt: Attempt,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit,

    audioPlayerState: AudioPlayerState,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    playbackErrorUrl: String?
) {
    var selectedTab by rememberSaveable(
        attempt.id
    ) {
        mutableStateOf(EvaluationTab.FLUENCY)
    }

    Column(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = CardPadding, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant
        )

        HistoryRecordingPlayback(
            audioUrl = attempt.audioUrl?.takeIf { it.isNotBlank() },
            audioPlayerState = audioPlayerState,
            playbackErrorUrl = playbackErrorUrl,
            onAudioClick = onAudioClick,
            onSeekTo = onSeekTo
        )

        if (attempt.isAwaitingGrade) {
            AssessmentProgress(attempt.stages)
            return@Column
        }
        if (attempt.status != AttemptStatus.DONE) return@Column

        CompactEvaluationTabs(selectedTab = selectedTab, onTabSelected = { selectedTab = it })

        EvaluationContent(
            attempt = attempt,
            selectedTab = selectedTab,
            onWordClick = onWordClick,
            onIssueClick = onIssueClick
        )
    }
}

@Composable
private fun AssessmentProgress(stages: Map<AssessmentStage, StageStatus>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AssessmentStage.entries.forEach { stage ->
            val status = stages[stage] ?: StageStatus.PENDING
            val title = when (stage) {
                AssessmentStage.ASR -> R.string.attempt_stage_asr
                AssessmentStage.PRONUNCIATION -> R.string.attempt_stage_pronunciation
                AssessmentStage.FEATURES -> R.string.attempt_stage_features
                AssessmentStage.JUDGE -> R.string.attempt_stage_judge
            }
            val description = stringResource(
                when (status) {
                    StageStatus.PENDING -> R.string.attempt_stage_pending
                    StageStatus.RUNNING -> R.string.attempt_status_processing
                    StageStatus.DONE -> R.string.attempt_stage_done
                    StageStatus.FAILED -> R.string.attempt_status_failed
                    StageStatus.SKIPPED -> R.string.attempt_stage_skipped
                }
            )
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) { stateDescription = description },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val icon = Modifier.size(16.dp)
                val colors = MaterialTheme.colorScheme
                when (status) {
                    StageStatus.PENDING -> Box(icon.border(1.5.dp, colors.outline, CircleShape))
                    StageStatus.RUNNING -> CircularProgressIndicator(modifier = icon, strokeWidth = 2.dp)
                    StageStatus.DONE -> Icon(Icons.Default.CheckCircle, null, icon, MaterialTheme.extendedColors.completedText)
                    StageStatus.FAILED -> Icon(Icons.Default.Close, null, icon, colors.error)
                    StageStatus.SKIPPED -> Box(icon, contentAlignment = Alignment.Center) {
                        Text("—", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
                Text(
                    text = stringResource(title),
                    style = if (status == StageStatus.RUNNING) MaterialTheme.typography.labelMedium
                        else MaterialTheme.typography.bodySmall,
                    color = when (status) {
                        StageStatus.RUNNING -> colors.primary
                        StageStatus.FAILED -> colors.error
                        else -> colors.onSurfaceVariant
                    }
                )
            }
        }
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

private fun EvaluationTab.titleRes(): Int {
    return when (this) {
        EvaluationTab.FLUENCY -> R.string.fluency
        EvaluationTab.PRONUNCIATION -> R.string.pronunciation
        EvaluationTab.VOCABULARY -> R.string.vocabulary
        EvaluationTab.GRAMMAR -> R.string.grammar
    }
}
