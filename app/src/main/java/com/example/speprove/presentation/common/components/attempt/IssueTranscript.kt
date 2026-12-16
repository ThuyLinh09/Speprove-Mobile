package com.example.speprove.presentation.common.components.attempt

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.attempt.AlignmentStatus
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.IssueSeverity
import com.example.speprove.presentation.common.models.TranscriptWord
import com.example.speprove.presentation.common.utils.toTranscriptWords
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

private data class IssueRange(
    val issue: AssessmentIssue,
    val startOffset: Int,
    val endOffset: Int
)

private fun buildIssueRanges(words: List<TranscriptWord>, issues: List<AssessmentIssue>): List<IssueRange> {
    val wordStarts = IntArray(words.size)
    for (index in 1 until words.size) {
        wordStarts[index] = wordStarts[index - 1] + words[index - 1].text.length + 1
    }

    return issues.mapNotNull { issue ->
        val start = issue.startWordIndex ?: return@mapNotNull null
        val end = issue.endWordIndex ?: return@mapNotNull null
        if (start !in words.indices || end !in start..words.lastIndex) return@mapNotNull null

        IssueRange(issue, wordStarts[start], wordStarts[end] + words[end].text.length)
    }
}

@Composable
fun IssueTranscript(
    transcript: String,
    issues: List<AssessmentIssue>,
    onIssueClick: (AssessmentIssue) -> Unit
) {

    val words = remember(transcript) {
        transcript.toTranscriptWords()
    }

    val text = remember(words) {
        words.joinToString(" ") { it.text }
    }

    val issueRanges = remember(words, issues) { buildIssueRanges(words, issues) }

    var textLayoutResult by remember(text) {
        mutableStateOf<TextLayoutResult?>(null)
    }

    val issueMajorBackground = MaterialTheme.extendedColors.issueMajorBackground
    val issueMinorBackground = MaterialTheme.extendedColors.issueMinorBackground
    val issueMajorText = MaterialTheme.extendedColors.issueMajorText
    val issueMinorText = MaterialTheme.extendedColors.issueMinorText

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(issueRanges, textLayoutResult) {
                detectTapGestures { position ->
                    val layout = textLayoutResult ?: return@detectTapGestures
                    val offset = layout.getOffsetForPosition(position)
                    issueRanges.firstOrNull { offset in it.startOffset..it.endOffset }
                        ?.let { onIssueClick(it.issue) }
                }
            }
    ) {
        val annotatedText = buildAnnotatedString {
            append(text)

            issueRanges.forEach { (issue, startOffset, endOffset) ->
                val textColor = when (issue.severity) {
                    IssueSeverity.MAJOR -> issueMajorText
                    IssueSeverity.MINOR -> issueMinorText
                    null -> MaterialTheme.colorScheme.onSurface
                }

                addStyle(
                    style = SpanStyle(
                        color = textColor
                    ),
                    start = startOffset,
                    end = minOf(endOffset + 1, text.length)
                )
            }
        }
        Text(
            text = annotatedText,
            style = MaterialTheme.typography.bodyMedium,
            onTextLayout = {
                textLayoutResult = it
            },
            modifier = Modifier.drawBehind {
                val layout = textLayoutResult ?: return@drawBehind

                issueRanges.forEach { (issue, startOffset, endOffset) ->
                    val backgroundColor = when (issue.severity) {
                        IssueSeverity.MAJOR -> issueMajorBackground
                        IssueSeverity.MINOR -> issueMinorBackground
                        null -> return@forEach
                    }
                    val startLine = layout.getLineForOffset(startOffset)
                    val endLine = layout.getLineForOffset(endOffset)

                    for (line in startLine..endLine) {
                        val lineStart = layout.getLineStart(line)
                        val lineEnd = layout.getLineEnd(line)

                        val highlightStart = maxOf(
                            startOffset,
                            lineStart
                        )

                        val highlightEnd = minOf(
                            endOffset,
                            lineEnd
                        )

                        if (highlightStart >= highlightEnd) continue

                        val startBox = layout.getBoundingBox(highlightStart)
                        val endBox = layout.getBoundingBox(highlightEnd - 1)

                        val left = if (line == startLine) {
                            startBox.left
                        } else {
                            0f
                        }

                        val right = if (line == endLine) {
                            endBox.right
                        } else {
                            size.width
                        }

                        drawRoundRect(
                            color = backgroundColor,
                            topLeft = Offset(
                                x = left,
                                y = startBox.top + 6
                            ),
                            size = Size(
                                width = right - left,
                                height = startBox.height - 6
                            ),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                    }
                }
            }
        )
    }

}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF
)
@Composable
private fun IssueTranscriptPreview() {
    val transcript =
        "I think people should have more opportunities to travel because it helps them learn new things"

    val issues = listOf(
        AssessmentIssue(
            spanText = "people should have",
            suggestion = "people should be given",
            reason = "This expression is not grammatically natural in this context.",
            severity = IssueSeverity.MAJOR,
            startWordIndex = 2,
            endWordIndex = 4,
            alignmentStatus = AlignmentStatus.ALIGNED,
            alignmentConfidence = 0.98
        ),
        AssessmentIssue(
            spanText = "learn new things",
            suggestion = "gain new experiences",
            reason = "This vocabulary choice is understandable but could be more precise.",
            severity = IssueSeverity.MINOR,
            startWordIndex = 11,
            endWordIndex = 13,
            alignmentStatus = AlignmentStatus.ALIGNED,
            alignmentConfidence = 0.95
        )
    )

    SpeproveTheme {
        IssueTranscript(
            transcript = transcript,
            issues = issues,
            {}
        )
    }
}
