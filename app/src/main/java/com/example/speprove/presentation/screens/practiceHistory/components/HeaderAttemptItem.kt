package com.example.speprove.presentation.screens.practiceHistory.components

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.presentation.common.utils.toDisplayDateTime
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun HeaderAttemptItem(
    attempt: Attempt,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = 20.dp,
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
                if (attempt.status == 2) {
                    Text(
                        text = attempt.createdAt.toDisplayDateTime(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    val colors = MaterialTheme.colorScheme
                    val statusLabel: String
                    val statusBackgroundColor: Color
                    val statusTextColor: Color

                    when (attempt.status) {
                        0 -> {
                            statusLabel = stringResource(R.string.attempt_status_preparing)
                            statusBackgroundColor = MaterialTheme.extendedColors.preparingBackground
                            statusTextColor = MaterialTheme.extendedColors.preparingText
                        }

                        1 -> {
                            statusLabel = stringResource(R.string.attempt_status_processing)
                            statusBackgroundColor = MaterialTheme.extendedColors.processingBackground
                            statusTextColor = MaterialTheme.extendedColors.processingText
                        }

                        3 -> {
                            statusLabel = stringResource(R.string.attempt_status_failed)
                            statusBackgroundColor = MaterialTheme.extendedColors.failedBackground
                            statusTextColor = MaterialTheme.extendedColors.failedText
                        }

                        else -> {
                            statusLabel = stringResource(R.string.attempt_status_unknown)
                            statusBackgroundColor = colors.surfaceVariant
                            statusTextColor = colors.onSurfaceVariant
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusBackgroundColor
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusTextColor,
                            modifier = Modifier.padding(
                                horizontal = 10.dp,
                                vertical = 5.dp
                            )
                        )
                    }
                }

                OverallBand(attempt.scores?.overall)
            }


            if(!isExpanded){
                Row(
                    modifier = Modifier.fillMaxWidth()
                ){
                    Text(
                        modifier = Modifier.weight(1f),
                        text = attempt.transcriptPreview?: "",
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
private fun OverallBand(
    band: Double?
) {
    val extendedColors = MaterialTheme.extendedColors

    val (backgroundColor, textColor) = when {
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

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = backgroundColor
    ) {
        Text(
            text = band?.let { "Band %.1f".format(it) } ?: "—",
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 5.dp
            ),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun HeaderAttemptItemPreview(){
//    val result = Attempt(
//        id = "attempt-001",
//        audioUrl = "https://example.com/audio/attempt-001.mp3",
//        isPublic = false,
//        analysisProfile = null,
//        transcriptPreview = """
//            I think learning English is important because it gives
//            people more opportunities to communicate with others.
//        """.trimIndent(),
//        scores = null,
//        analysisMeta = null,
//        createdAt = "2026-09-25T08:30:00Z",
//        updatedAt = "2026-09-25T08:35:00Z"
//    )
//    SpeproveTheme() {
//        HeaderAttemptItem(
//            attempt = result,
//            isExpanded = false,
//            onClick = {}
//        )
//    }

}