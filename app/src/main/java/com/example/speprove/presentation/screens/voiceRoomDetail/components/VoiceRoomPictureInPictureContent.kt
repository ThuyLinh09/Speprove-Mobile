package com.example.speprove.presentation.screens.voiceRoomDetail.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
internal fun VoiceRoomPictureInPictureContent(
    roomTitle: String,
    participantName: String?,
    participantAvatar: String?,
    participantSpeaking: Boolean,
    status: String,
    microphoneActive: Boolean,
    showIssue: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = roomTitle,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = if (microphoneActive) Icons.Default.Mic else Icons.Default.MicOff,
                    contentDescription = stringResource(if (microphoneActive) R.string.voice_room_mic_enabled
                        else R.string.voice_room_mic_disabled),
                    modifier = Modifier.size(18.dp),
                    tint = if (microphoneActive) colors.primary else colors.onSurfaceVariant
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = if (showIssue) colors.errorContainer else colors.surfaceContainerLowest,
                contentColor = if (showIssue) colors.onErrorContainer else colors.onSurface
            ) content@ {
                if (showIssue) {
                    Box(Modifier.fillMaxSize().padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                        Text(status, style = MaterialTheme.typography.titleSmall,
                            maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    return@content
                }
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = if (participantSpeaking) colors.primaryContainer else colors.surfaceContainerHigh,
                        contentColor = if (participantSpeaking) colors.onPrimaryContainer else colors.onSurfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val initial = participantName?.trim()?.take(1)?.uppercase().orEmpty()
                            if (initial.isBlank()) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            } else {
                                Text(initial, style = MaterialTheme.typography.labelMedium)
                            }
                            if (!LocalInspectionMode.current && !participantAvatar.isNullOrBlank()) {
                                AsyncImage(participantAvatar, contentDescription = null,
                                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        if (!participantName.isNullOrBlank()) {
                            Text(participantName, style = MaterialTheme.typography.labelMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(status, style = MaterialTheme.typography.labelSmall,
                            color = if (participantSpeaking) colors.primary else colors.onSurfaceVariant,
                            maxLines = if (participantName.isNullOrBlank()) 2 else 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Preview(name = "Call PiP · Light", widthDp = 224, heightDp = 126)
@Preview(name = "Call PiP · Dark", widthDp = 224, heightDp = 126, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoiceRoomPictureInPicturePreview() {
    SpeproveTheme {
        VoiceRoomPictureInPictureContent(
            roomTitle = "Weekend speaking",
            participantName = "Minh Nguyen",
            participantAvatar = null,
            participantSpeaking = true,
            status = stringResource(R.string.voice_room_speaking),
            microphoneActive = false
        )
    }
}

@Preview(name = "Call PiP Mic On · Light", widthDp = 224, heightDp = 126)
@Preview(name = "Call PiP Mic On · Dark", widthDp = 224, heightDp = 126, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoiceRoomPictureInPictureMicOnPreview() {
    SpeproveTheme {
        VoiceRoomPictureInPictureContent(
            roomTitle = "Weekend speaking",
            participantName = "Minh Nguyen",
            participantAvatar = null,
            participantSpeaking = false,
            status = stringResource(R.string.voice_room_pip_in_call),
            microphoneActive = true
        )
    }
}

@Preview(name = "Call PiP Ended · Light", widthDp = 224, heightDp = 126)
@Preview(name = "Call PiP Ended · Dark", widthDp = 224, heightDp = 126, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoiceRoomPictureInPictureEndedPreview() {
    SpeproveTheme {
        VoiceRoomPictureInPictureContent(
            roomTitle = stringResource(R.string.voice_room_title),
            participantName = null,
            participantAvatar = null,
            participantSpeaking = false,
            status = stringResource(R.string.voice_room_pip_room_ended),
            microphoneActive = false,
            showIssue = true
        )
    }
}
