package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.presentation.common.components.voiceRoom.VoiceRoomCard

@Composable
internal fun VoiceRoomDetailBody(
    room: VoiceRoom?,
    leaving: Boolean,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (room != null) {
            VoiceRoomCard(room)
            Text(stringResource(R.string.voice_room_entry_ready), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.voice_room_audio_pending), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(stringResource(R.string.voice_room_session_missing))
        }
        Button(onClick = onLeave, enabled = !leaving, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(when {
                leaving -> R.string.voice_room_leaving
                room == null -> R.string.back
                else -> R.string.voice_room_leave
            }))
        }
    }
}
