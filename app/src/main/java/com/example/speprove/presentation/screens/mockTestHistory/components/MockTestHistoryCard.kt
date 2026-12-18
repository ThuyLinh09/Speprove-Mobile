package com.example.speprove.presentation.screens.mockTestHistory.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus.COMPLETED
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus.FAILED
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus.IN_PROGRESS
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus.NOT_STARTED
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus.PROCESSING
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus.UNKNOWN
import com.example.speprove.presentation.common.config.getMockTestModeInfo
import com.example.speprove.presentation.common.utils.toDisplayDateTime
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun MockTestHistoryCard(
    session: SpeakingSession,
    onResume: () -> Unit,
    onViewResult: () -> Unit,
    onRetry: () -> Unit,
    isRetrying: Boolean,
    canRetry: Boolean
) {
    val mode = session.type?.let(::getMockTestModeInfo)
    val date = remember(session.startedAt) {
        session.startedAt?.takeIf { it.isNotBlank() }?.toDisplayDateTime()
    }
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceBright
    ) {
        Column(Modifier.padding(CardPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    mode?.partLabel ?: stringResource(R.string.attempt_status_unknown),
                    modifier = Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
                    style = MaterialTheme.typography.titleMedium
                )
                SessionStatus(session, isRetrying)
            }
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    date ?: stringResource(R.string.mock_test_history_date_unknown),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                when (session.status) {
                    NOT_STARTED, IN_PROGRESS -> if (mode != null) HistoryAction(
                        stringResource(
                            if (session.status == NOT_STARTED) R.string.mock_test_history_start
                            else R.string.mock_test_history_resume
                        ),
                        Icons.Default.PlayArrow,
                        onResume
                    )
                    PROCESSING, UNKNOWN -> Unit
                    COMPLETED -> HistoryAction(
                        stringResource(R.string.mock_test_history_view_result),
                        Icons.AutoMirrored.Filled.ArrowForward,
                        onViewResult
                    )
                    FAILED -> if (session.refundedAt == null && !isRetrying) {
                        HistoryAction(
                            stringResource(R.string.mock_test_history_retry), Icons.Default.Refresh,
                            onRetry, enabled = canRetry
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.width(4.dp))
        Icon(icon, null, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SessionStatus(session: SpeakingSession, isRetrying: Boolean) {
    val status = if (isRetrying) PROCESSING else session.status
    val (background, foreground) = sessionStatusColors(status, session)
    val label = when (status) {
        NOT_STARTED -> stringResource(R.string.mock_test_history_not_started)
        IN_PROGRESS -> stringResource(R.string.mock_test_history_in_progress)
        PROCESSING -> stringResource(R.string.mock_test_history_processing)
        COMPLETED -> session.result?.overall?.let { stringResource(R.string.mock_selection_band, it.toString()) }
            ?: stringResource(R.string.mock_test_history_completed)
        FAILED -> stringResource(
            if (session.refundedAt == null) R.string.mock_test_history_failed
            else R.string.mock_test_history_refunded
        )
        UNKNOWN -> stringResource(R.string.attempt_status_unknown)
    }
    Surface(shape = RoundedCornerShape(10.dp), color = background, contentColor = foreground) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isRetrying) {
                CircularProgressIndicator(Modifier.size(14.dp), color = foreground, strokeWidth = 2.dp)
            }
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun sessionStatusColors(
    status: SpeakingSessionStatus,
    session: SpeakingSession
): Pair<Color, Color> {
    val colors = MaterialTheme.extendedColors
    val band = session.result?.overall
    return when (status) {
        NOT_STARTED, IN_PROGRESS -> colors.preparingBackground to colors.preparingText
        PROCESSING -> colors.processingBackground to colors.processingText
        COMPLETED -> when {
            band == null -> colors.completedBackground to colors.completedText
            band >= 7.0 -> colors.bandHighBackground to colors.bandHighText
            band >= 6.0 -> colors.bandMediumBackground to colors.bandMediumText
            else -> colors.bandLowBackground to colors.bandLowText
        }
        FAILED -> if (session.refundedAt != null) colors.completedBackground to colors.completedText
            else colors.failedBackground to colors.failedText
        UNKNOWN -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
}
