package com.example.speprove.presentation.common.components.audio

import android.content.res.Configuration
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.SpeproveTheme

private val WaveRadii = floatArrayOf(0.16f, 0.28f, 0.40f)

@Composable
fun AudioPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val animation = if (isPlaying) {
        rememberInfiniteTransition(label = "volume").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing)
            ),
            label = "wave"
        )
    } else null

    IconButton(onClick = onClick, enabled = !isPlaying) {
        val iconColor = MaterialTheme.colorScheme.primary
        Canvas(
            modifier = Modifier.size(64.dp),
            contentDescription = stringResource(
                if (isPlaying) R.string.practice_playing_question else R.string.practice_play_question
            )
        ) {
            val width = size.width
            val height = size.height
            drawRect(
                color = iconColor,
                topLeft = Offset(width * 0.05f, height * 0.40f),
                size = Size(width * 0.16f, height * 0.20f)
            )
            val speaker = Path().apply {
                moveTo(width * 0.21f, height * 0.40f)
                lineTo(width * 0.38f, height * 0.23f)
                lineTo(width * 0.38f, height * 0.77f)
                lineTo(width * 0.21f, height * 0.60f)
                close()
            }
            drawPath(speaker, iconColor)

            val progress = animation?.value ?: 0f
            val center = Offset(width * 0.38f, height * 0.50f)
            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            WaveRadii.forEachIndexed { index, fraction ->
                val radius = width * fraction
                var waveProgress = progress - index * 0.2f
                if (waveProgress < 0f) waveProgress += 1f
                drawArc(
                    color = iconColor,
                    startAngle = -35f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = stroke,
                    alpha = 1f - waveProgress
                )
            }
        }
    }
}

@Preview(name = "Question audio · Light")
@Preview(name = "Question audio · Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AudioPlayButtonPreview() {
    SpeproveTheme {
        Surface {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                AudioPlayButton(isPlaying = false, onClick = {})
                AudioPlayButton(isPlaying = true, onClick = {})
            }
        }
    }
}

