package com.example.speprove.presentation.common.components.audio

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun AudioPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit
) {

    IconButton(
        onClick = onClick,
        enabled = !isPlaying
    ) {
        Box(
            modifier = Modifier.size(64.dp)
        ) {
            val iconColor = MaterialTheme.colorScheme.primary

            val transition = rememberInfiniteTransition(
                label = "volume"
            )

            val animatedProgress by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 1000,
                        easing = LinearEasing
                    )
                ),
                label = "wave"
            )
            val progress = if (isPlaying) {
                animatedProgress
            } else {
                0f
            }
            Canvas(
                modifier = Modifier.matchParentSize()
            ) {


                // Phần hình chữ nhật của loa
                drawRect(
                    color = iconColor,
                    topLeft = Offset(
                        x = size.width * 0.05f,
                        y = size.height * 0.40f
                    ),
                    size = Size(
                        width = size.width * 0.16f,
                        height = size.height * 0.20f
                    )
                )

                // Phần tam giác của loa
                val speaker = Path().apply {

                    moveTo(
                        size.width * 0.21f,
                        size.height * 0.40f
                    )

                    lineTo(
                        size.width * 0.38f,
                        size.height * 0.23f
                    )

                    lineTo(
                        size.width * 0.38f,
                        size.height * 0.77f
                    )

                    lineTo(
                        size.width * 0.21f,
                        size.height * 0.60f
                    )

                    close()
                }

                drawPath(
                    path = speaker,
                    color = iconColor
                )

                // SOUND WAVES
                drawWave(
                    center = Offset(
                        size.width * 0.38f,
                        size.height * 0.50f
                    ),
                    radius = size.width * 0.16f,
                    progress = progress,
                    delay = 0f,
                    color = iconColor
                )

                drawWave(
                    center = Offset(
                        size.width * 0.38f,
                        size.height * 0.50f
                    ),
                    radius = size.width * 0.28f,
                    progress = progress,
                    delay = 0.2f,
                    color = iconColor
                )

                drawWave(
                    center = Offset(
                        size.width * 0.38f,
                        size.height * 0.50f
                    ),
                    radius = size.width * 0.40f,
                    progress = progress,
                    delay = 0.4f,
                    color = iconColor
                )
            }
        }
    }

}
private fun DrawScope.drawWave(
    center: Offset,
    radius: Float,
    progress: Float,
    delay: Float,
    color: Color
) {
    var waveProgress = progress - delay

    if (waveProgress < 0f) {
        waveProgress += 1f
    }

    drawArc(
        color = color,
        startAngle = -35f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(
            center.x - radius,
            center.y - radius
        ),
        size = Size(
            radius * 2,
            radius * 2
        ),
        style = Stroke(
            width = 3.dp.toPx(),
            cap = StrokeCap.Round
        ),
        alpha = 1f - waveProgress
    )
}
@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun AudioPreview(){
    SpeproveTheme() {
        AudioPlayButton(
            false,
            {}
        )
    }
}

