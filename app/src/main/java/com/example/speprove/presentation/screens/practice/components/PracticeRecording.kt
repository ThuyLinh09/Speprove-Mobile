package com.example.speprove.presentation.screens.practice.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.components.audio.AudioPlayback
import com.example.speprove.presentation.ui.theme.DialogShape
import com.example.speprove.presentation.ui.theme.SpeproveTheme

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

@Composable
fun RecordedAudioDialog(
    currentPosition: Int,
    duration: Int,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onDelete: () -> Unit,
    onSubmit: () -> Unit,
    gradingFee: @Composable () -> Unit,
    priceAvailable: Boolean,
    isLoading: Boolean = false,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    canSubmit: Boolean = true,
    playbackErrorMessage: String? = null,
    canRetryPlayback: Boolean = true,
    onRecordAgain: (() -> Unit)? = null,
) {
    BackHandler(enabled = true) {

    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ){
        Card(
            modifier = Modifier
                .fillMaxWidth(),
            shape = DialogShape
        ){
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)
            ) {

                Text(
                    text = stringResource(R.string.your_recording),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider( color = MaterialTheme.colorScheme.outlineVariant )
                Spacer(Modifier.height(16.dp))
                if (!isSubmitting) {
                    if (playbackErrorMessage != null) {
                        Text(playbackErrorMessage, color = MaterialTheme.colorScheme.error)
                        if (canRetryPlayback) {
                            TextButton(onClick = onPlayPause) {
                                Text(stringResource(R.string.practice_retry_recording_playback))
                            }
                        }
                    } else AudioPlayback(
                        currentPosition = currentPosition,
                        duration = duration,
                        isPlaying = isPlaying,
                        isLoading = isLoading,
                        onAudioClick = onPlayPause,
                        onSeekTo = onSeekTo,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(16.dp))
                if (onRecordAgain == null) {
                    Text(
                        text = stringResource(R.string.review_recording),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (errorMessage != null) {
                    if (onRecordAgain == null) Spacer(Modifier.height(12.dp))
                    Text(errorMessage, color = MaterialTheme.colorScheme.error)
                    if (canSubmit && onRecordAgain == null) {
                        Text(
                            stringResource(R.string.practice_submit_recording_kept),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (!isSubmitting) {
                    gradingFee()
                    Spacer(Modifier.height(12.dp))
                }
                if (onRecordAgain != null) {
                    Button(onClick = onRecordAgain, enabled = priceAvailable, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.record_again))
                    }
                    TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.delete))
                    }
                    return@Column
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDelete,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete"
                        )

                        Text(
                            text = stringResource(R.string.delete),
                            modifier = Modifier.padding(start = 4.dp),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = onSubmit,
                        enabled = !isSubmitting && priceAvailable && canSubmit,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(imageVector = Icons.Default.Send, contentDescription = "Submit")
                        }

                        Text(
                            text = stringResource(when {
                                isSubmitting -> R.string.practice_submitting
                                errorMessage != null && canSubmit -> R.string.practice_retry_submit
                                else -> R.string.submit
                            }),
                            modifier = Modifier.padding(start = 4.dp),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi =  true)
private fun RecordedAudioDialogPreview(){
    SpeproveTheme() {
        RecordedAudioDialog(
            2,
            5,
            false,
            {},
            {},
            {},
            {},
            gradingFee = {},
            priceAvailable = true
        )
    }
}
