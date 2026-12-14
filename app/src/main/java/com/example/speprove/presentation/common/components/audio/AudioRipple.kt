package com.example.speprove.presentation.common.components.audio

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp

@Composable
fun AudioRipple(
    icon: ImageVector,
    isAnimating: Boolean,
    modifier: Modifier = Modifier,
    rippleColor: Color = MaterialTheme.colorScheme.primary,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    durationMillis: Int = 2000,
    rippleCount: Int = 4,
    maxAlpha: Float = 0.12f,
    iconSize: Dp = 34.dp,
) {
    Box(
        modifier = modifier.size(180.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isAnimating) {
            RippleCircles(
                color = rippleColor,
                durationMillis = durationMillis,
                rippleCount = rippleCount,
                maxAlpha = maxAlpha
            )
        }

        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(rippleColor.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun RippleCircles(
    color: Color,
    durationMillis: Int,
    rippleCount: Int,
    maxAlpha: Float
) {
    val transition = rememberInfiniteTransition(
        label = "audio_ripple"
    )

    val progressList = List(rippleCount) { index ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = durationMillis,
                    easing = LinearEasing
                ),
                initialStartOffset = StartOffset(
                    offsetMillis = index * durationMillis / rippleCount
                )
            ),
            label = "ripple_$index"
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val maxRadius = size.minDimension * 0.48f
        val minRadius = maxRadius * 0.12f

        progressList.forEach { progressState ->
            val progress = progressState.value

            val radius = minRadius +
                    (maxRadius - minRadius) * progress

            val alpha = maxAlpha * (1f - progress)

            drawCircle(
                color = color.copy(alpha = alpha),
                radius = radius,
                center = center,
                style = Stroke(width = 20.dp.toPx())
            )
        }
    }
}
