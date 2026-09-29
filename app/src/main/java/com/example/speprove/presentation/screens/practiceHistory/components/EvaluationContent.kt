package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptWordAssessment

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

                    Text(
                        text = evaluation.band.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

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

                    Text(
                        text = evaluation.band.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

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

                    Text(
                        text = evaluation.band.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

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

                    Text(
                        text = evaluation.band.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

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