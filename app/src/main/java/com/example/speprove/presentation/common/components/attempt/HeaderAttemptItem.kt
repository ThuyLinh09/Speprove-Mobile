package com.example.speprove.presentation.common.components.attempt

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.utils.toBand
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
    val shareAction = onShareClick?.takeIf { attempt.status == AttemptStatus.DONE }
    Column(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = CardPadding, vertical = if (shareAction != null) 12.dp else 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(Modifier.align(Alignment.CenterVertically).padding(end = 8.dp)) {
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
                attempt.status == AttemptStatus.DONE -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OverallBand(attempt.summary?.overall)
                    if (shareAction != null) {
                        AttemptPrivacyButton(attempt.isPublic, shareAction)
                    }
                }
                else -> AttemptStatusBadge(attempt.status)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttemptPrivacyButton(isPublic: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val visibility = stringResource(if (isPublic) R.string.attempt_public else R.string.attempt_private)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(visibility) } },
        state = rememberTooltipState()
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier.semantics { stateDescription = visibility },
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (isPublic) colors.primaryContainer else colors.surfaceContainerHigh,
                contentColor = if (isPublic) colors.primary else colors.onSurfaceVariant
            )
        ) {
            Icon(
                imageVector = if (isPublic) Icons.Rounded.Public else Icons.Rounded.Lock,
                contentDescription = stringResource(R.string.attempt_change_visibility),
                modifier = Modifier.size(20.dp)
            )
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
        text = band?.let { stringResource(R.string.mock_selection_band, it.toBand()) } ?: "—",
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
