package com.example.speprove.presentation.screens.practice.recording

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.components.audio.AudioPlayback
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun RecordedAudioDialog(
    currentPosition: Int,
    duration: Int,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onDelete: () -> Unit,
    onSubmit: () -> Unit,
    isLoading: Boolean = false,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    canSubmit: Boolean = true,
    playbackErrorMessage: String? = null,
    canRetryPlayback: Boolean = true,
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
            shape = RoundedCornerShape(20.dp)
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
                Text(
                    text = stringResource(R.string.review_recording),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (errorMessage != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(errorMessage, color = MaterialTheme.colorScheme.error)
                    if (canSubmit) {
                        Text(
                            stringResource(R.string.practice_submit_recording_kept),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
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
                        enabled = !isSubmitting && canSubmit,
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
            {}
        )
    }
}
