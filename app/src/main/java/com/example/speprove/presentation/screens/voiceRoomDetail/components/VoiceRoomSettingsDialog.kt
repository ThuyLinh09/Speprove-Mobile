package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType
import com.example.speprove.domain.params.voiceRoom.UpdateVoiceRoomParams
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.FilterOption
import com.example.speprove.presentation.common.components.voiceRoom.labelRes
import com.example.speprove.presentation.screens.voiceRoom.components.VoiceRoomDropdown
import com.example.speprove.presentation.screens.voiceRoom.components.VoiceRoomPinField
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState

@Composable
internal fun VoiceRoomSettingsDialog(
    state: VoiceRoomDetailUiState,
    onDismiss: () -> Unit,
    onSave: (UpdateVoiceRoomParams) -> Unit
) {
    val room = state.room ?: return
    var title by rememberSaveable(room.id) { mutableStateOf(room.title) }
    var topic by rememberSaveable(room.id) { mutableStateOf(room.topicType) }
    var level by rememberSaveable(room.id) { mutableStateOf(room.level) }
    var maximum by rememberSaveable(room.id) { mutableStateOf(room.maxParticipants) }
    var privateRoom by rememberSaveable(room.id) { mutableStateOf(room.isPrivate) }
    var pin by remember(room.id) { mutableStateOf(room.pinCode.orEmpty()) }
    var pinEdited by remember(room.id) { mutableStateOf(false) }
    var speakingPolicy by rememberSaveable(room.id) { mutableStateOf(room.speakingPolicy) }
    var questionPinPolicy by rememberSaveable(room.id) { mutableStateOf(room.questionPinPolicy) }
    var welcome by rememberSaveable(room.id) { mutableStateOf(room.welcomeMessage.orEmpty()) }
    LaunchedEffect(room.pinCode) { if (!pinEdited) pin = room.pinCode.orEmpty() }
    val busy = state.hostBusy || state.leaveState == UiRequestState.Loading
    val valid = title.isNotBlank() && title.trim().length <= 100 && maximum in 2..10 &&
        maximum >= room.currentParticipants && (!privateRoom || pin.matches(Regex("[0-9]{6}"))) && welcome.length <= 300
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy),
        title = { Text(stringResource(R.string.voice_room_settings)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.voice_room_name_label)) },
                    isError = title.isNotEmpty() && title.isBlank())
                Text(stringResource(R.string.voice_room_topic_label), style = MaterialTheme.typography.labelLarge)
                VoiceRoomDropdown(VoiceRoomTopicType.entries.map { FilterOption(it, stringResource(it.labelRes())) },
                    topic, { topic = it }, enabled = !busy)
                Text(stringResource(R.string.voice_room_level_label), style = MaterialTheme.typography.labelLarge)
                VoiceRoomDropdown(VoiceRoomLevel.entries.map { FilterOption(it, stringResource(it.labelRes())) },
                    level, { level = it }, enabled = !busy)
                Text(stringResource(R.string.voice_room_max_participants), style = MaterialTheme.typography.labelLarge)
                VoiceRoomDropdown((maxOf(2, room.currentParticipants)..10).map {
                    FilterOption(it, stringResource(R.string.voice_room_people_option, it))
                }, maximum, { maximum = it }, enabled = !busy)
                if (maximum < room.currentParticipants) Text(
                    stringResource(R.string.voice_room_settings_capacity, room.currentParticipants),
                    color = MaterialTheme.colorScheme.error)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.voice_room_private), modifier = Modifier.weight(1f))
                    Switch(checked = privateRoom, onCheckedChange = { privateRoom = it }, enabled = !busy)
                }
                if (privateRoom) VoiceRoomPinField(pin, { pinEdited = true; pin = it }, enabled = !busy)
                PolicySwitch(stringResource(R.string.voice_room_allow_speaking), speakingPolicy, !busy) { speakingPolicy = it }
                PolicySwitch(stringResource(R.string.voice_room_allow_question_pin), questionPinPolicy, !busy) { questionPinPolicy = it }
                Text(stringResource(R.string.voice_room_speaking_policy_hint), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = welcome, onValueChange = { welcome = it.take(300) }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4,
                    label = { Text(stringResource(R.string.voice_room_welcome_message)) },
                    supportingText = { Text(stringResource(R.string.voice_room_welcome_length, welcome.length)) })
                if (state.hostActionState is UiRequestState.Error) state.hostMessageRes?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(enabled = state.isHost && !busy && valid, onClick = {
                onSave(UpdateVoiceRoomParams(title.trim(), topic, level, maximum, privateRoom,
                    pin.takeIf { privateRoom }, speakingPolicy, questionPinPolicy, welcome.trim()))
            }) {
                if (busy) CircularProgressIndicator(Modifier.size(16.dp).padding(end = 4.dp), strokeWidth = 2.dp)
                Text(stringResource(if (busy) R.string.voice_room_host_updating else R.string.voice_room_save_settings))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun PolicySwitch(label: String, policy: VoiceRoomPolicy, enabled: Boolean, onChange: (VoiceRoomPolicy) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = policy == VoiceRoomPolicy.ALL,
            onCheckedChange = { onChange(if (it) VoiceRoomPolicy.ALL else VoiceRoomPolicy.HOST_ONLY) }, enabled = enabled)
    }
}
