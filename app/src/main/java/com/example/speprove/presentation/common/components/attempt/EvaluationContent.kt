package com.example.speprove.presentation.common.components.attempt

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun EvaluationContent(
    attempt: Attempt,
    selectedTab: EvaluationTab,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (selectedTab) {

            EvaluationTab.FLUENCY -> {
                attempt.evaluation?.fluency?.let { evaluation ->

                    FluencyTranscript(
                        transcript = attempt.transcript ?: "",
                        pauses = attempt.fluencyMetrics?.pauses.orEmpty()
                    )

                    FeedbackSection(
                        strengths = evaluation.strengths,
                        limitations = evaluation.limitations
                    )
                }
            }

            EvaluationTab.PRONUNCIATION -> {
                attempt.evaluation?.pronunciation?.let { evaluation ->

                    TranscriptLegend()
                    PronunciationTranscript(
                        transcript = attempt.transcript ?: "",
                        wordAssessments = attempt.wordAssessments.orEmpty(),
                        onWordClick = onWordClick
                    )

                    FeedbackSection(
                        strengths = evaluation.strengths,
                        limitations = evaluation.limitations
                    )
                }
            }

            EvaluationTab.VOCABULARY -> {
                attempt.evaluation?.lexical?.let { evaluation ->

                    if (evaluation.issues.orEmpty().isNotEmpty()) TranscriptLegend()
                    IssueTranscript(
                        transcript = attempt.transcript ?: "",
                        issues = evaluation.issues.orEmpty(),
                        onIssueClick = onIssueClick
                    )

                    FeedbackSection(
                        strengths = evaluation.strengths,
                        limitations = evaluation.limitations
                    )
                }
            }

            EvaluationTab.GRAMMAR -> {
                attempt.evaluation?.grammar?.let { evaluation ->

                    if (evaluation.issues.orEmpty().isNotEmpty()) TranscriptLegend()
                    IssueTranscript(
                        transcript = attempt.transcript ?: "",
                        issues = evaluation.issues.orEmpty(),
                        onIssueClick = onIssueClick
                    )

                    FeedbackSection(
                        strengths = evaluation.strengths,
                        limitations = evaluation.limitations
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedbackSection(
    strengths: List<String>?,
    limitations: List<String>?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant
        )
        if (!strengths.isNullOrEmpty()) {
            Text(
                text = stringResource(R.string.evaluation_strengths),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.extendedColors.bandHighText
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                strengths.forEach { item ->
                    Text(
                        text = "• $item",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (!limitations.isNullOrEmpty()) {
            Text(
                text = stringResource(R.string.evaluation_limitations),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.extendedColors.bandMediumText
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                limitations.forEach { item ->
                    Text(
                        text = "• $item",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun TranscriptLegend() {
    val colors = MaterialTheme.extendedColors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Triple(R.string.transcript_major, colors.issueMajorBackground, colors.issueMajorText),
            Triple(R.string.transcript_minor, colors.issueMinorBackground, colors.issueMinorText)
        ).forEach { (label, background, text) ->
            Text(
                stringResource(label),
                Modifier.background(background, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                color = text
            )
        }
    }
}
