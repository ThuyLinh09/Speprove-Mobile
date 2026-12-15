package com.example.speprove.presentation.common.components.audio

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
internal fun HistoryRecordingPlayback(
    audioUrl: String?,
    audioPlayerState: AudioPlayerState,
    playbackErrorUrl: String?,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit
) {
    val player = audioPlayerState.takeIf { audioUrl != null && it.url == audioUrl }
    val hasError = audioUrl != null && (playbackErrorUrl == audioUrl || player?.error == true)
    val playback = player?.takeUnless { hasError } ?: AudioPlayerState()

    Column(Modifier.fillMaxWidth()) {
        AudioPlayback(
            currentPosition = playback.currentPosition,
            duration = playback.duration,
            isPlaying = playback.isPlaying,
            isLoading = playback.isLoading,
            onAudioClick = onAudioClick,
            onSeekTo = onSeekTo,
            enabled = audioUrl != null,
            modifier = Modifier.fillMaxWidth()
        )
        if (hasError) {
            Spacer(Modifier.height(6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.extendedColors.issueMajorBackground,
                contentColor = MaterialTheme.extendedColors.issueMajorText
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.practice_history_recording_error),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(
                        onClick = onAudioClick,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.extendedColors.issueMajorText
                        )
                    ) { Text(stringResource(R.string.retry)) }
                }
            }
            Spacer(Modifier.height(8.dp))
        } else if (audioUrl == null) {
            Text(
                text = stringResource(R.string.practice_history_recording_unavailable),
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AudioPlayback(
    currentPosition: Int,
    duration: Int,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    isLoading: Boolean = false,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    enabled: Boolean = true,
) {

    Column(
        modifier = modifier
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(horizontal = 3.dp).size(20.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                IconButton(
                    onClick = onAudioClick,
                    enabled = enabled,
                    modifier = Modifier.size(26.dp),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause recording" else "Play recording",
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Slider(
                value = currentPosition.coerceIn(0, duration.coerceAtLeast(0)).toFloat(),
                enabled = enabled && !isLoading && duration > 0,
                onValueChange = {
                    onSeekTo(it.toInt())
                },
                valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                colors = SliderDefaults.colors(
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(0.5f),
                    thumbColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .padding(horizontal = 4.dp)
                    .graphicsLayer {
                        scaleY = 0.65f
                    }
            )
            Text(
                text = formatTime(currentPosition) +"/" + formatTime(duration),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatTime(milliseconds: Int): String {
    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%01d:%02d".format(minutes, seconds)
}

@Composable
@Preview(showBackground = true)
private fun AudioPlaybackPreview(){
    SpeproveTheme() {
        AudioPlayback(
            0,
            10,
            isPlaying = false,
            onAudioClick = {},
            onSeekTo = {}
        )
    }
}
