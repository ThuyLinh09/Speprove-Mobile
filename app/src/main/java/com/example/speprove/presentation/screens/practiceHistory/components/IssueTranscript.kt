package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.speprove.domain.models.attempt.AlignmentStatus
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.IssueSeverity
import com.example.speprove.presentation.common.models.TranscriptWord
import com.example.speprove.presentation.common.utils.toTranscriptWords
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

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

    var textLayoutResult by remember {
        mutableStateOf<TextLayoutResult?>(null)
    }

    val issueMajorBackground = MaterialTheme.extendedColors.issueMajorBackground
    val issueMinorBackground = MaterialTheme.extendedColors.issueMinorBackground
    val issueMajorText = MaterialTheme.extendedColors.issueMajorText
    val issueMinorText = MaterialTheme.extendedColors.issueMinorText

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(issues, textLayoutResult) {
                detectTapGestures { position ->
                    val layout = textLayoutResult ?: return@detectTapGestures

                    val offset = layout.getOffsetForPosition(position)

                    val clickedIssue = issues.firstOrNull { issue ->
                        val start = issue.startWordIndex ?: return@firstOrNull false
                        val end = issue.endWordIndex ?: return@firstOrNull false

                        val startOffset = words
                            .take(start)
                            .sumOf { it.text.length + 1 }

                        val endOffset = words
                            .take(end + 1)
                            .sumOf { it.text.length } +
                                words.take(end).size

                        offset in startOffset..endOffset
                    }
                    clickedIssue?.let(onIssueClick)

                }
            }
    ) {
        val annotatedText = buildAnnotatedString {
            append(text)

            issues.forEach { issue ->
                val startWordIndex = issue.startWordIndex ?: return@forEach
                val endWordIndex = issue.endWordIndex ?: return@forEach

                val startOffset = words
                    .take(startWordIndex)
                    .sumOf { it.text.length + 1 }

                val endOffset = words
                    .take(endWordIndex + 1)
                    .sumOf { it.text.length } +
                        words.take(endWordIndex).size

                val textColor = when (issue.severity?.lowercase()) {
                    "major" -> issueMajorText
                    "minor" -> issueMinorText
                    else -> MaterialTheme.colorScheme.onSurface
                }

                addStyle(
                    style = SpanStyle(
                        color = textColor
                    ),
                    start = startOffset,
                    end = endOffset + 1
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

                issues.forEach { issue ->
                    val startWordIndex = issue.startWordIndex ?: return@forEach
                    val endWordIndex = issue.endWordIndex ?: return@forEach

                    val startOffset = words
                        .take(startWordIndex)
                        .sumOf { it.text.length + 1 }

                    val endOffset = words
                        .take(endWordIndex + 1)
                        .sumOf { it.text.length } +
                            words.take(endWordIndex).size

                    val startLine = layout.getLineForOffset(startOffset)
                    val endLine = layout.getLineForOffset(endOffset)

                    val backgroundColor = when (issue.severity?.lowercase()) {
                        "major" -> issueMajorBackground
                        "minor" -> issueMinorBackground
                        else -> Color.Transparent
                    }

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
            severity = "MAJOR",
            startWordIndex = 2,
            endWordIndex = 4,
            alignmentStatus = AlignmentStatus.ALIGNED,
            alignmentConfidence = 0.98
        ),
        AssessmentIssue(
            spanText = "learn new things",
            suggestion = "gain new experiences",
            reason = "This vocabulary choice is understandable but could be more precise.",
            severity = "MINOR",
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