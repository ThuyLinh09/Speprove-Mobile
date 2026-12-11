package com.example.speprove.presentation.screens.practice.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.R

@Composable
fun RecordingAudioButton(
    isRecording: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 64.dp,
    onClick: () -> Unit
) {
    val label = stringResource(if (isRecording) R.string.practice_stop_recording else R.string.practice_start_recording)
    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(CircleShape)
            .background(
                MaterialTheme.colorScheme.primary
            )
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {

        if (!isRecording) {

            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(size * (30f / 64f))
            )

        } else {
            RecordingBars()
        }
    }
}

@Composable
private fun RecordingBars() {

    val transition = rememberInfiniteTransition(
        label = "recording_bars"
    )

    val height1 by transition.animateFloat(
        initialValue = 8f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 500,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )

    val height2 by transition.animateFloat(
        initialValue = 16f,
        targetValue = 38f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 450,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )

    val height3 by transition.animateFloat(
        initialValue = 10f,
        targetValue = 32f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 550,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )

    Row(
        modifier = Modifier.height(45.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        RecordingBar(height1)
        RecordingBar(height2)
        RecordingBar(height3)
    }
}

@Composable
private fun RecordingBar(
    height: Float
) {
    Box(
        modifier = Modifier
            .size(
                width = 4.dp,
                height = height.dp
            )
            .clip(CircleShape)
            .background(
                MaterialTheme.colorScheme.onPrimary
            )
    )
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun RecordingAudioButtonScreen() {
    SpeproveTheme {
        RecordingAudioButton(
            onClick = {}
        )
    }
}
