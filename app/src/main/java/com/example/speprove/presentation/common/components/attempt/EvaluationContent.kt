package com.example.speprove.presentation.common.components.attempt

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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

                    EvaluationBand(evaluation.band)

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

                    EvaluationBand(evaluation.band)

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

                    EvaluationBand(evaluation.band)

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

                    EvaluationBand(evaluation.band)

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
private fun EvaluationBand(
    band: Double?
) {
    val extendedColors = MaterialTheme.extendedColors

    val (backgroundColor, textColor) = when {
        band == null -> {
            MaterialTheme.colorScheme.surfaceVariant to
                    MaterialTheme.colorScheme.onSurfaceVariant
        }

        band >= 7.0 -> {
            extendedColors.bandHighBackground to
                    extendedColors.bandHighText
        }

        band >= 6.0 -> {
            extendedColors.bandMediumBackground to
                    extendedColors.bandMediumText
        }

        else -> {
            extendedColors.bandLowBackground to
                    extendedColors.bandLowText
        }
    }

    Surface(
        modifier = Modifier.size(36.dp),
        shape = CircleShape,
        color = backgroundColor,
        border = BorderStroke(
            width = 1.dp,
            color = textColor.copy(0.6f)
        )
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = band?.let { "%.1f".format(it) } ?: "—",
                style = MaterialTheme.typography.labelMedium,
                color = textColor
            )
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
