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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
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
import com.example.speprove.presentation.common.utils.toDisplayDateTime
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun HeaderAttemptItem(
    attempt: Attempt,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val showProcessingBadge = attempt.isAwaitingGrade
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = CardPadding,
                vertical = 18.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth()
            ){
                if (attempt.status == AttemptStatus.DONE || showProcessingBadge) {
                    Text(
                        text = attempt.createdAt.toDisplayDateTime(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    AttemptStatusBadge(attempt.status, shape = RoundedCornerShape(50))
                }

                if (showProcessingBadge) {
                    AttemptStatusBadge(attempt.status)
                } else if (attempt.refundedAt != null) {
                    val colors = MaterialTheme.extendedColors
                    AttemptBadge(stringResource(R.string.mock_test_history_refunded),
                        colors.completedBackground, colors.completedText, RoundedCornerShape(10.dp))
                } else {
                    OverallBand(attempt.summary?.overall)
                }
            }


            if(!isExpanded){
                val transcript = attempt.summary?.transcriptPreview.orEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth()
                ){
                    Text(
                        modifier = Modifier.weight(1f),
                        text = if (showProcessingBadge && transcript.isBlank()) {
                            stringResource(R.string.practice_history_recording_submitted)
                        } else transcript,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,

                        )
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
internal fun AttemptStatusBadge(
    status: AttemptStatus,
    shape: RoundedCornerShape = RoundedCornerShape(10.dp)
) {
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
    AttemptBadge(stringResource(label), background, foreground, shape)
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
    textColor: Color,
    shape: RoundedCornerShape = RoundedCornerShape(10.dp)
) {
    Surface(
        shape = shape,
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
