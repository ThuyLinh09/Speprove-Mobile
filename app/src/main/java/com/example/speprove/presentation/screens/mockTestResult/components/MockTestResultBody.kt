package com.example.speprove.presentation.screens.mockTestResult.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PaintingStyle.Companion.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speprove.R
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionResult
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.mockTestResult.MockTestResultUiState
import com.example.speprove.presentation.common.components.attempt.AttemptCard
import com.example.speprove.presentation.common.utils.toDisplayDateTime
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun MockTestResultBody(
    state: MockTestResultUiState,
    onAttemptItemClick: (String) -> Unit,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        val session = state.session

        if (session?.status == 3 && session.result != null) {

            OverallResultCard(
                session = session
            )

            CriteriaScoreSection(
                session = session
            )

            val sortedAttempts = session.attempts.sortedWith(
                compareBy({ it.part }, { it.order })
            )

            if (sortedAttempts.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Chi tiết bài thi",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    sortedAttempts
                        .groupBy { it.part }
                        .forEach { (part, partAttempts) ->

                            PartResultSection(
                                part = part,
                                attempts = partAttempts,
                                state = state,
                                onAttemptItemClick = onAttemptItemClick,
                                onWordClick = onWordClick,
                                onIssueClick = onIssueClick,
                                onAudioClick = onAudioClick,
                                onSeekTo = onSeekTo
                            )
                        }
                }
            }

        } else {
            PendingResultContent(
                status = session?.status ?:0
            )
        }
    }
}

@Composable
private fun OverallResultCard(
    session: SpeakingSession
) {
    val score = session.result?.overall
    val progress = ((score ?: 0.0) / 9.0)
        .toFloat()
        .coerceIn(0f, 1f)

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val extended = MaterialTheme.extendedColors
    val (scoreColor, scoreBackground) = criteriaScoreColors(score, extended)

    val testType = when (session.type) {
        "mock_p1" -> "Speaking Part 1"
        "mock_p2" -> "Speaking Part 2"
        "mock_p3" -> "Speaking Part 3"
        "full_test" -> "Full Speaking Test"
        else -> "Speaking Test"
    }

    val feedback = when {
        score == null -> "Chưa có đánh giá"
        score >= 8.0 -> "Excellent performance!"
        score >= 7.0 -> "Very good performance!"
        score >= 6.0 -> "Good performance!"
        score >= 5.0 -> "Keep improving!"
        else -> "Keep practicing!"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header gradient
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(primary, tertiary)
                        )
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {

                        Text(
                            text = testType,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SessionMetaItem(
                        icon = Icons.Default.CalendarToday,
                        value = session.startedAt?.toDisplayDateTime() ?: "Chưa có thời gian",
                        modifier = Modifier.weight(1.5f),
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )

                }

            }

            // Score section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Box(
                    modifier = Modifier.size(156.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 11.dp.toPx()

                        drawArc(
                            color = scoreBackground,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(
                                width = strokeWidth,
                                cap = StrokeCap.Round
                            )
                        )

                        if (score != null) {
                            drawArc(
                                color = scoreColor,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(
                                    width = strokeWidth,
                                    cap = StrokeCap.Round
                                )
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = score?.let { "%.1f".format(it) } ?: "—",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = scoreColor
                        )

                        Text(
                            text = "OVERALL SCORE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = scoreColor
                    )

                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionMetaItem(
    icon: ImageVector,
    value: String,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = contentColor
        )

        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CriteriaScoreSection(
    session: SpeakingSession
) {
    val extended = MaterialTheme.extendedColors
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outlineVariant
    val onSurface = MaterialTheme.colorScheme.onSurface

    val criteria = listOf(
        Pair(
            stringResource(R.string.fluency),
            session.result?.fluency
        ),
        Pair(
            stringResource(R.string.pronunciation),
            session.result?.pronunciation
        ),
        Pair(
            stringResource(R.string.vocabulary),
            session.result?.lexical
        ),
        Pair(
            stringResource(R.string.grammar),
            session.result?.grammar
        ),

    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = surface),
        border = BorderStroke(1.dp, outline)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "Speaking Criteria",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = onSurface
            )

            criteria.forEachIndexed { index, (title, score) ->
                val (accentColor, accentBackground) = criteriaScoreColors(score, extended)
                val progress = ((score ?: 0.0) / 9.0).toFloat().coerceIn(0f, 1f)

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(accentColor, CircleShape)
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = onSurface
                        )

                        Text(
                            text = score?.let { String.format("%.1f", it)} ?: "—",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(accentBackground, CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(8.dp)
                                .background(accentColor, CircleShape)
                        )
                    }
                }

                if (index < criteria.lastIndex) {
                    HorizontalDivider(color = outline)
                }
            }
        }
    }
}

@Composable
private fun criteriaScoreColors(
    score: Double?,
    colors: com.example.speprove.presentation.ui.theme.ExtendedColors
): Pair<Color, Color> = when {
    score == null -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
    score >= 7.0 -> colors.bandHighText to colors.bandHighBackground
    score >= 6.0 -> colors.bandMediumText to colors.bandMediumBackground
    else -> colors.bandLowText to colors.bandLowBackground
}

@Composable
private fun PartResultSection(
    part: Int,
    attempts: List<Attempt>,
    state: MockTestResultUiState,
    onAttemptItemClick: (String) -> Unit,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    ) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Part $part",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "${attempts.size} câu",
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 4.dp
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        attempts.forEach { attempt ->
            AttemptCard(
                attempt = attempt,
                detailAttempt = state.selectedAttempt,
                isExpanded = state.expandedId == attempt.id,
                onClick = {
                    onAttemptItemClick(attempt.id)
                },
                onWordClick = onWordClick,
                onIssueClick = onIssueClick,
                audioPlayerState = state.audioPlayerState,
                onAudioClick = onAudioClick,
                onSeekTo = onSeekTo
            )

            if (state.expandedId == attempt.id && state.selectedAttempt?.id != attempt.id) {
                when (val detailState = state.attemptDetailState) {
                    UiRequestState.Loading -> Box(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                    is UiRequestState.Error -> Text(
                        text = detailState.exception.message ?: "Không thể tải chi tiết câu trả lời.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    else -> Unit
                }
            }

        }
    }
}

@Composable
private fun PendingResultContent(
    status: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(40.dp),
            strokeWidth = 3.dp
        )

        Text(
            text = if (status == 2) {
                "Bài thi đang được chấm điểm."
            } else {
                "Kết quả chưa sẵn sàng."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MockTestResultBodyPreview() {
    SpeproveTheme {
        MockTestResultBody(
            state = MockTestResultUiState(
                resultState = UiRequestState.Success,
                session = SpeakingSession(
                    id = "session_01",
                    userId = "user_01",
                    forecastId = "forecast_01",
                    voiceId = null,
                    type = "full_test",
                    status = 3,
                    result = SpeakingSessionResult(
                        overall = 6.5,
                        fluency = 6.5,
                        lexical = 7.0,
                        grammar = 6.0,
                        pronunciation = 4.5
                    ),
                    startedAt = "2026-11-05T09:00:00Z",
                    finishedAt = "2026-11-05T09:15:00Z",
                    refundedAt = null,
                    scoringQueuedAt = null,
                    retryCount = 0,
                    attempts = emptyList()
                ),
            ),
            {},
            {},
            {},
            {},
            {}
        )
    }
}
