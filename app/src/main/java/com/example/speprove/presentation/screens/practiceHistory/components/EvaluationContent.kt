package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.ui.theme.SpeproveTheme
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