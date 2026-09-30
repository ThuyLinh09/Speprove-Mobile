package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import com.example.speprove.domain.models.attempt.FluencyPause
import com.example.speprove.presentation.common.utils.toTranscriptWords
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun FluencyTranscript(
    transcript: String,
    pauses: List<FluencyPause>
) {
    val mildThreshold = 0.5
    val severeThreshold = 1.0
    val words = remember(transcript) {
        transcript.toTranscriptWords()
    }

    val pauseByWordIndex = remember(pauses) {
        pauses
            .filter {
                it.duration >= mildThreshold
            }
            .associateBy {
                it.afterWordIndex
            }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        words.forEach { word ->

            Text(
                text = word.text,
                style = MaterialTheme.typography.bodyMedium
            )

            pauseByWordIndex[word.index]?.let { pause ->
                val color = when {
                    pause.duration >= severeThreshold -> MaterialTheme.extendedColors.issueMajorText
                    else -> MaterialTheme.extendedColors.issueMinorText
                }

                var showPauseInfo by remember { mutableStateOf(false) }

                Box {
                    if (showPauseInfo) {
                        var showAbove by remember {
                            mutableStateOf(true)
                        }

                        Popup(
                            popupPositionProvider = PausePopupPositionProvider(
                                margin = 16,
                                gap = 8
                            ) {
                                showAbove = it
                            },
                            onDismissRequest = {
                                showPauseInfo = false
                            }
                        ) {
                            PauseInfoPopup(
                                duration = pause.duration,
                                showAbove = showAbove
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .offset(y = 10.dp)
                            .width(14.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                color = color,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable {
                                showPauseInfo = !showPauseInfo
                            }
                    )
                }

            }
        }
    }
}

private class PausePopupPositionProvider(
    private val margin: Int,
    private val gap: Int,
    private val onPlacementChanged: (Boolean) -> Unit
) : PopupPositionProvider {

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {

        val spaceAbove = anchorBounds.top
        val spaceBelow = windowSize.height - anchorBounds.bottom

        val showAbove =
            spaceAbove >= popupContentSize.height + gap + margin ||
                    spaceAbove > spaceBelow

        onPlacementChanged(showAbove)

        val x = anchorBounds.center.x -
                popupContentSize.width / 2

        val y = if (showAbove) {
            anchorBounds.top -
                    popupContentSize.height -
                    gap
        } else {
            anchorBounds.bottom + gap
        }

        return IntOffset(
            x = x.coerceIn(
                margin,
                windowSize.width -
                        popupContentSize.width -
                        margin
            ),
            y = y.coerceIn(
                margin,
                windowSize.height -
                        popupContentSize.height -
                        margin
            )
        )
    }
}

@Composable
private fun PauseInfoPopup(
    duration: Double,
    showAbove: Boolean
) {
    val isSevere = duration >= 1.0

    val accentColor = if (isSevere) {
        MaterialTheme.extendedColors.issueMajorText
    } else {
        MaterialTheme.extendedColors.issueMinorText
    }

    val backgroundColor = if (isSevere) {
        MaterialTheme.extendedColors.issueMajorBackground
    } else {
        MaterialTheme.extendedColors.issueMinorBackground
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        if (!showAbove) {
            PauseArrow(
                pointingUp = true,
                color = backgroundColor
            )
        }

        Surface(
            shape = RoundedCornerShape(6.dp),
            color = backgroundColor,
            shadowElevation = 2.dp,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = 6.dp,
                    vertical = 2.dp
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.fluency_pause),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )

                Text(
                    text = "${"%.2f".format(duration)}s",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor
                )
            }
        }

        if (showAbove) {
            PauseArrow(
                pointingUp = false,
                color = backgroundColor
            )
        }
    }
}

@Composable
private fun PauseArrow(
    pointingUp: Boolean,
    color: Color
) {
    Canvas(
        modifier = Modifier
            .width(16.dp)
            .height(8.dp)
    ) {
        val path = Path().apply {
            if (pointingUp) {
                moveTo(0f, size.height)
                lineTo(size.width / 2f, 0f)
                lineTo(size.width, size.height)
            } else {
                moveTo(0f, 0f)
                lineTo(size.width / 2f, size.height)
                lineTo(size.width, 0f)
            }

            close()
        }

        drawPath(
            path = path,
            color = color
        )
    }
}
@Preview(showBackground = true)
@Composable
private fun FluencyTranscriptPreview() {
    val transcript = "I currently live in Ho Chi Minh City and I really enjoy living here"

    val pauses = listOf(
        FluencyPause(
            startTime = 2.72,
            endTime = 2.73,
            duration = 0.01,
            afterWordIndex = 0
        ),
        FluencyPause(
            startTime = 3.64,
            endTime = 4.21,
            duration = 0.57,
            afterWordIndex = 1
        ),
        FluencyPause(
            startTime = 5.20,
            endTime = 5.85,
            duration = 0.65,
            afterWordIndex = 5
        ),
        FluencyPause(
            startTime = 6.10,
            endTime = 7.30,
            duration = 1.20,
            afterWordIndex = 7
        )
    )

    SpeproveTheme() {
        FluencyTranscript(
            transcript = transcript,
            pauses = pauses
        )
    }
}
