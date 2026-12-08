package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.example.speprove.R
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomHostAction

@Composable
internal fun VoiceRoomParticipantMenu(enabled: Boolean, onAction: (VoiceRoomHostAction) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.voice_room_manage_member))
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            listOf(VoiceRoomHostAction.UNMUTE, VoiceRoomHostAction.MUTE, VoiceRoomHostAction.TRANSFER,
                VoiceRoomHostAction.KICK).forEach { action ->
                DropdownMenuItem(text = { Text(stringResource(action.labelRes())) },
                    onClick = { expanded = false; onAction(action) })
            }
        }
    }
}
