package com.example.speprove.presentation.common.components.audio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.presentation.common.audio.MICROPHONE_TEST_SECONDS

@Composable
internal fun MicrophoneCheck(
    audioPlayerState: AudioPlayerState,
    enabled: Boolean,
    isMicTesting: Boolean,
    micLevel: Float,
    onTestMicrophone: () -> Unit,
    recordingPath: String?,
    onMyAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.mock_test_microphone),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall
            )
            TextButton(onClick = onTestMicrophone, enabled = enabled && !isMicTesting) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.mock_test_check_microphone),
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
        if (isMicTesting) {
            Text(
                text = stringResource(R.string.mock_test_microphone_recording, MICROPHONE_TEST_SECONDS),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            MicLevelMeter(level = micLevel, modifier = Modifier.fillMaxWidth())
        } else if (recordingPath != null) {
            val recordingPlayer = audioPlayerState.takeIf { it.url == recordingPath }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceContainerHighest
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mock_test_microphone_recording_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    AudioPlayback(
                        currentPosition = recordingPlayer?.currentPosition ?: 0,
                        duration = recordingPlayer?.duration ?: 0,
                        isPlaying = recordingPlayer?.isPlaying == true,
                        isLoading = recordingPlayer?.isLoading == true,
                        enabled = enabled,
                        onAudioClick = onMyAudioClick,
                        onSeekTo = onSeekTo
                    )
                }
            }
        }
    }
}

@Composable
private fun MicLevelMeter(
    level: Float,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val normalizedLevel = level.coerceIn(0f, 1f)

    val animatedLevel by animateFloatAsState(
        targetValue = normalizedLevel,
        animationSpec = tween(durationMillis = 100),
        label = "mic-level"
    )

    val targetColor = when {
        normalizedLevel >= 0.9f -> colors.error
        normalizedLevel >= 0.65f -> colors.tertiary
        else -> colors.primary
    }

    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 120),
        label = "mic-meter-color"
    )

    Box(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(
                colors.surfaceContainerHighest
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedLevel)
                .clip(RoundedCornerShape(50))
                .background(animatedColor)
        )
    }
}
