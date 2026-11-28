package com.example.speprove.presentation.screens.mockTestHistory.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.presentation.ui.theme.extendedColors
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@Composable
fun MockTestHistoryCard(
    session: SpeakingSession,
    onResume: () -> Unit,
    onViewResult: () -> Unit,
    onRetry: () -> Unit,
    isRetrying: Boolean,
    canRetry: Boolean = true
) {
    val (statusBackground, statusColor) = sessionStatusColors(session)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = session.typeLabel(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    SessionStatus(session)
                }

                Text(
                    text = session.startedAt?.let {
                        formatHistoryDate(it)
                    } ?: "Chưa bắt đầu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (session.status) {
                0, 1 -> ActionChip(
                    text = stringResource(R.string.mock_test_history_resume),
                    icon = Icons.Default.PlayArrow,
                    background = statusBackground,
                    foreground = statusColor,
                    onClick = onResume
                )

                2 -> Text(
                    text = stringResource(R.string.mock_test_history_processing_action),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor
                )

                3 -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = session.result?.overall?.toString() ?: "--",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                        Text(
                            text = stringResource(R.string.mock_test_history_band),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    ActionChip(
                        text = stringResource(R.string.mock_test_history_view_result),
                        icon = Icons.Default.Visibility,
                        background = statusBackground,
                        foreground = statusColor,
                        onClick = onViewResult
                    )
                }

                4 -> {
                    if (session.refundedAt == null) {
                        ActionChip(
                            text = stringResource(
                                if (isRetrying) {
                                    R.string.mock_test_history_retrying
                                } else {
                                    R.string.mock_test_history_retry
                                }
                            ),
                            icon = Icons.Default.Refresh,
                            background = statusBackground,
                            foreground = statusColor,
                            onClick = onRetry,
                            enabled = canRetry && !isRetrying,
                            loading = isRetrying
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun ActionChip(
    text: String,
    icon: ImageVector,
    background: Color,
    foreground: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = background,
        shape = RoundedCornerShape(9.dp)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 11.dp,
                vertical = 9.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = foreground,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                color = foreground,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SessionStatus(session: SpeakingSession) {
    val (background, foreground) = sessionStatusColors(session)

    val text = when (session.status) {
        0, 1 -> stringResource(R.string.mock_test_history_in_progress)
        2 -> stringResource(R.string.mock_test_history_processing)
        3 -> stringResource(R.string.mock_test_history_completed)
        4 -> stringResource(
            if (session.refundedAt == null) {
                R.string.mock_test_history_failed
            } else {
                R.string.mock_test_history_refunded
            }
        )
        else -> "Không xác định"
    }

    Box(
        modifier = Modifier
            .background(background, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = foreground,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun sessionStatusColors(
    session: SpeakingSession
): Pair<Color, Color> {
    val colors = MaterialTheme.extendedColors

    return when (session.status) {
        0, 1 -> colors.preparingBackground to colors.preparingText
        2 -> colors.processingBackground to colors.processingText
        3 -> colors.completedBackground to colors.completedText
        4 -> if (session.refundedAt == null) {
            colors.failedBackground to colors.failedText
        } else {
            colors.completedBackground to colors.completedText
        }
        else -> MaterialTheme.colorScheme.surfaceVariant to
                MaterialTheme.colorScheme.onSurfaceVariant
    }
}

private fun formatHistoryDate(isoDate: String): String = try {
    val parsed = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSX", Locale.US).parse(isoDate)
        ?: SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssX", Locale.US).parse(isoDate)
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    }.format(parsed)
} catch (_: Exception) {
    isoDate
}

private fun SpeakingSession.typeLabel(): String = when (type) {
    "mock_p1" -> "Part 1"
    "mock_p2" -> "Part 2"
    "mock_p3" -> "Part 3"
    "full_test" -> "Full Test"
    else -> type
}



@Preview(
    name = "Mock Test History - All Status",
    showBackground = true,
    backgroundColor = 0xFFF5F7FA,
    widthDp = 400,
    heightDp = 1000
)
@Composable
private fun MockTestHistoryAllStatusPreview() {
    val sessions = listOf(
        SpeakingSession(
            id = "1",
            userId = "user_1",
            forecastId = "forecast_1",
            voiceId = null,
            type = "mock_p1",
            status = 0,
            result = null,
            startedAt = "2026-11-04T08:30:00.000Z",
            finishedAt = null,
            refundedAt = null,
            scoringQueuedAt = null,
            retryCount = 0
        ),
        SpeakingSession(
            id = "2",
            userId = "user_1",
            forecastId = "forecast_1",
            voiceId = null,
            type = "mock_p2",
            status = 1,
            result = null,
            startedAt = "2026-11-04T09:00:00.000Z",
            finishedAt = null,
            refundedAt = null,
            scoringQueuedAt = null,
            retryCount = 0
        ),
        SpeakingSession(
            id = "3",
            userId = "user_1",
            forecastId = "forecast_1",
            voiceId = null,
            type = "mock_p3",
            status = 2,
            result = null,
            startedAt = "2026-11-03T14:00:00.000Z",
            finishedAt = null,
            refundedAt = null,
            scoringQueuedAt = "2026-11-03T14:10:00.000Z",
            retryCount = 0
        ),
        SpeakingSession(
            id = "4",
            userId = "user_1",
            forecastId = "forecast_1",
            voiceId = null,
            type = "full_test",
            status = 3,
            result = null,
            startedAt = "2026-11-02T10:00:00.000Z",
            finishedAt = "2026-11-02T10:20:00.000Z",
            refundedAt = null,
            scoringQueuedAt = null,
            retryCount = 0
        ),
        SpeakingSession(
            id = "5",
            userId = "user_1",
            forecastId = "forecast_1",
            voiceId = null,
            type = "mock_p1",
            status = 4,
            result = null,
            startedAt = "2026-11-01T08:00:00.000Z",
            finishedAt = null,
            refundedAt = null,
            scoringQueuedAt = null,
            retryCount = 2
        ),
        SpeakingSession(
            id = "6",
            userId = "user_1",
            forecastId = "forecast_1",
            voiceId = null,
            type = "mock_p2",
            status = 4,
            result = null,
            startedAt = "2026-10-31T08:00:00.000Z",
            finishedAt = null,
            refundedAt = "2026-10-31T08:05:00.000Z",
            scoringQueuedAt = null,
            retryCount = 2
        )
    )

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            sessions.forEach { session ->
                MockTestHistoryCard(
                    session = session,
                    onResume = {},
                    onRetry = {},
                    onViewResult = {},
                    isRetrying = false
                )
            }
        }
    }
}
