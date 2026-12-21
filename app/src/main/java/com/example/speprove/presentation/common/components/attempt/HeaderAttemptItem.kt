package com.example.speprove.presentation.common.components.attempt

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.utils.toDisplayDateTime
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun HeaderAttemptItem(
    attempt: Attempt,
    isExpanded: Boolean,
    onShareClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val failed = attempt.status == AttemptStatus.FAILED
    Column(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = CardPadding, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = attempt.createdAt.toDisplayDateTime(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (attempt.status == AttemptStatus.DONE && attempt.summary?.estimated == true) {
                    Text(
                        text = stringResource(R.string.assessment_result_estimated),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            when {
                failed && attempt.refundedAt != null -> {
                    val colors = MaterialTheme.extendedColors
                    AttemptBadge(
                        stringResource(R.string.mock_test_history_refunded),
                        colors.completedBackground,
                        colors.completedText
                    )
                }
                attempt.status == AttemptStatus.DONE -> OverallBand(attempt.summary?.overall)
                else -> AttemptStatusBadge(attempt.status)
            }
        }
        if (attempt.status == AttemptStatus.DONE && onShareClick != null) {
            TextButton(onClick = onShareClick) {
                Icon(
                    if (attempt.isPublic) Icons.Rounded.Public else Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    stringResource(if (attempt.isPublic) R.string.attempt_public else R.string.attempt_private),
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
        if (failed || !isExpanded) {
            val transcript = attempt.summary?.transcriptPreview.orEmpty()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = when {
                        failed -> stringResource(ErrorMessageProvider.assessmentFailure(attempt.failureCode))
                        attempt.isAwaitingGrade && transcript.isBlank() -> stringResource(R.string.practice_history_recording_submitted)
                        else -> transcript
                    },
                    style = if (failed) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    maxLines = if (failed) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isExpanded) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun AttemptStatusBadge(status: AttemptStatus) {
    val colors = MaterialTheme.extendedColors
    val (label, background, foreground) = when (status) {
        AttemptStatus.PENDING -> Triple(
            R.string.attempt_status_preparing, colors.preparingBackground, colors.preparingText
        )
        AttemptStatus.SCORING -> Triple(
            R.string.attempt_status_processing, colors.processingBackground, colors.processingText
        )
        AttemptStatus.FAILED -> Triple(
            R.string.attempt_status_failed, colors.failedBackground, colors.failedText
        )
        AttemptStatus.DONE -> return
        AttemptStatus.UNKNOWN -> Triple(
            R.string.attempt_status_unknown,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    AttemptBadge(stringResource(label), background, foreground)
}

@Composable
internal fun OverallBand(
    band: Double?
) {
    val (backgroundColor, textColor) = bandColors(band)
    AttemptBadge(
        text = band?.let { stringResource(R.string.mock_selection_band, "%.1f".format(it)) } ?: "—",
        backgroundColor = backgroundColor,
        textColor = textColor
    )
}

@Composable
internal fun bandColors(band: Double?): Pair<Color, Color> {
    val extendedColors = MaterialTheme.extendedColors
    return when {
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
}

@Composable
private fun AttemptBadge(
    text: String,
    backgroundColor: Color,
    textColor: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 5.dp
            ),
            style = MaterialTheme.typography.labelMedium,
            color = textColor
        )
    }
}
