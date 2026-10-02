package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.common.utils.toTranscriptWords
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun PronunciationTranscript(
    transcript: String,
    wordAssessments: List<AttemptWordAssessment>,
    onWordClick: (AttemptWordAssessment) -> Unit

) {
    val words = remember(transcript) {
        transcript.toTranscriptWords()
    }
    val assessmentByWordIndex = remember(wordAssessments) {
        wordAssessments.associateBy { it.wordIndex }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        words.forEach { word ->
            val assessment = assessmentByWordIndex[word.index]

            val highlight = assessment?.let {
                when {
                    it.errorType != null &&
                            !it.errorType.equals("None", ignoreCase = true) -> {
                        MaterialTheme.extendedColors.issueMajorBackground
                    }

                    (it.accuracyScore ?: 100) < 75 -> {
                        MaterialTheme.extendedColors.issueMajorBackground
                    }

                    (it.accuracyScore ?: 100) < 80 -> {
                        MaterialTheme.extendedColors.issueMinorBackground
                    }

                    else -> null
                }
            }

            val textColor = assessment?.let {
                when {
                    it.errorType != null &&
                            !it.errorType.equals("None", ignoreCase = true) -> {
                        MaterialTheme.extendedColors.issueMajorText
                    }

                    (it.accuracyScore ?: 100) < 75 -> {
                        MaterialTheme.extendedColors.issueMajorText
                    }

                    (it.accuracyScore ?: 100) < 80 -> {
                        MaterialTheme.extendedColors.issueMinorText
                    }

                    else -> null
                }
            }

            Box {
                Box(
                    modifier = Modifier
                        .background(
                            color = highlight ?: Color.Transparent,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable(
                            enabled = assessment != null
                        ) {
                            assessment?.let(onWordClick)
                        }
                        .padding(
                            horizontal = if (highlight != null) 4.dp else 0.dp,
                            vertical = if (highlight != null) 2.dp else 0.dp
                        )
                ) {
                    Text(
                        text = word.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor
                            ?: MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun PronunciationTranscriptPreview() {
    val transcript =
        "I currently live in Ho Chi Minh City and I really enjoy living here"

    val wordAssessments = listOf(
        AttemptWordAssessment(
            wordIndex = 0,
            word = "I",
            accuracyScore = 80,
            errorType = "None",
            startTime = null,
            endTime = null,
            punctuationAfter = "",
            expectedIpa = "aɪ",
            spokenIpa = "aɪ",
            phonemes = null
        ),

        AttemptWordAssessment(
            wordIndex = 1,
            word = "currently",
            accuracyScore = 42,
            errorType = "Mispronunciation",
            startTime = null,
            endTime = null,
            punctuationAfter = "",
            expectedIpa = "kʌɹəntli",
            spokenIpa = "fɔɹənlli",
            phonemes = null
        ),

        AttemptWordAssessment(
            wordIndex = 2,
            word = "live",
            accuracyScore = 91,
            errorType = "None",
            startTime = null,
            endTime = null,
            punctuationAfter = "",
            expectedIpa = "lɪv",
            spokenIpa = "lɪv",
            phonemes = null
        ),

        AttemptWordAssessment(
            wordIndex = 3,
            word = "in",
            accuracyScore = 72,
            errorType = "None",
            startTime = null,
            endTime = null,
            punctuationAfter = "",
            expectedIpa = "ɪn",
            spokenIpa = "ɪn",
            phonemes = null
        ),

        AttemptWordAssessment(
            wordIndex = 4,
            word = "Ho",
            accuracyScore = 75,
            errorType = "None",
            startTime = null,
            endTime = null,
            punctuationAfter = "",
            expectedIpa = null,
            spokenIpa = null,
            phonemes = null
        ),

        AttemptWordAssessment(
            wordIndex = 5,
            word = "Chi",
            accuracyScore = 79,
            errorType = "None",
            startTime = null,
            endTime = null,
            punctuationAfter = "",
            expectedIpa = null,
            spokenIpa = null,
            phonemes = null
        ),

        AttemptWordAssessment(
            wordIndex = 6,
            word = "Minh",
            accuracyScore = 80,
            errorType = "None",
            startTime = null,
            endTime = null,
            punctuationAfter = "",
            expectedIpa = null,
            spokenIpa = null,
            phonemes = null
        ),

        AttemptWordAssessment(
            wordIndex = 7,
            word = "City",
            accuracyScore = 90,
            errorType = "Mispronunciation",
            startTime = null,
            endTime = null,
            punctuationAfter = "",
            expectedIpa = null,
            spokenIpa = null,
            phonemes = null
        )
    )

    SpeproveTheme {
        PronunciationTranscript(
            transcript = transcript,
            wordAssessments = wordAssessments,
            {}
        )
    }
}

