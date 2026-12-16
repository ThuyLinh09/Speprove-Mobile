package com.example.speprove.presentation.screens.voiceRoom.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.res.Configuration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.components.voiceRoom.labelRes
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType
import com.example.speprove.domain.params.voiceRoom.CreateVoiceRoomParams
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.FilterOption
import com.example.speprove.presentation.ui.theme.DialogMargin
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
internal fun CreateVoiceRoomDialog(
    createdRoom: VoiceRoom?,
    creationUncertain: Boolean,
    checkingCreatedRoom: Boolean,
    creationCheckMessageRes: Int?,
    createState: UiRequestState,
    joinState: UiRequestState,
    joinErrorRes: Int?,
    onDismiss: () -> Unit,
    onConfirm: (CreateVoiceRoomParams) -> Unit,
    onCheckCreatedRoom: () -> Unit,
    onRetryCreation: () -> Unit
) {
    var title by rememberSaveable(createdRoom?.id) { mutableStateOf(createdRoom?.title.orEmpty()) }
    var topic by rememberSaveable(createdRoom?.id) { mutableStateOf(createdRoom?.topicType ?: VoiceRoomTopicType.FREE_TALK) }
    var level by rememberSaveable(createdRoom?.id) { mutableStateOf(createdRoom?.level ?: VoiceRoomLevel.ALL) }
    var maxParticipants by rememberSaveable(createdRoom?.id) { mutableStateOf(createdRoom?.maxParticipants ?: 2) }
    var isPrivate by rememberSaveable(createdRoom?.id) { mutableStateOf(createdRoom?.isPrivate ?: false) }
    var pinCode by remember(createdRoom?.id) { mutableStateOf(createdRoom?.pinCode.orEmpty()) }
    val busy = checkingCreatedRoom || createState == UiRequestState.Loading || joinState == UiRequestState.Loading
    val editable = !busy && createdRoom == null && !creationUncertain
    val valid = title.trim().isNotEmpty() && title.trim().length <= 100 &&
        (!isPrivate || pinCode.length == 6)
    val canRetryCreation = creationUncertain && creationCheckMessageRes == R.string.voice_room_creation_not_found
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        modifier = Modifier.padding(horizontal = DialogMargin).widthIn(max = 560.dp).fillMaxWidth(),
        properties = DialogProperties(
            dismissOnBackPress = !busy,
            dismissOnClickOutside = !busy,
            usePlatformDefaultWidth = false
        ),
        title = { Text(stringResource(R.string.voice_room_create)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    enabled = editable,
                    label = { Text(stringResource(R.string.voice_room_name_label)) },
                    supportingText = { Text(stringResource(R.string.voice_room_name_hint)) },
                    singleLine = true,
                    isError = title.isNotEmpty() && title.isBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.voice_room_topic_label), style = MaterialTheme.typography.labelLarge)
                VoiceRoomDropdown(
                    options = VoiceRoomTopicType.entries.map { FilterOption(it, stringResource(it.labelRes())) },
                    selected = topic, onSelected = { topic = it }, enabled = editable
                )
                Text(stringResource(R.string.voice_room_level_label), style = MaterialTheme.typography.labelLarge)
                VoiceRoomDropdown(
                    options = VoiceRoomLevel.entries.map { FilterOption(it, stringResource(it.labelRes())) },
                    selected = level, onSelected = { level = it }, enabled = editable
                )
                Text(stringResource(R.string.voice_room_max_participants), style = MaterialTheme.typography.labelLarge)
                VoiceRoomDropdown(
                    options = (2..10).map { FilterOption(it, stringResource(R.string.voice_room_people_option, it)) },
                    selected = maxParticipants, onSelected = { maxParticipants = it }, enabled = editable
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.voice_room_private), modifier = Modifier.weight(1f))
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it }, enabled = editable)
                }
                if (isPrivate) {
                    VoiceRoomPinField(value = pinCode, onValueChange = { pinCode = it }, enabled = editable)
                }
                if (createdRoom != null) {
                    Text(stringResource(R.string.voice_room_created_retry), style = MaterialTheme.typography.bodySmall)
                }
                if (creationUncertain) {
                    Text(
                        stringResource(creationCheckMessageRes ?: R.string.voice_room_creation_uncertain),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val errorRes = when {
                    joinState is UiRequestState.Error -> joinErrorRes ?: ErrorMessageProvider.get(joinState.exception)
                    !creationUncertain && createState is UiRequestState.Error -> ErrorMessageProvider.get(createState.exception)
                    else -> null
                }
                if (errorRes != null) {
                    Text(stringResource(errorRes), color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && (creationUncertain || createdRoom != null || valid),
                onClick = {
                    when {
                        canRetryCreation -> onRetryCreation()
                        creationUncertain -> onCheckCreatedRoom()
                        else -> onConfirm(CreateVoiceRoomParams(title.trim(), topic, level, maxParticipants,
                            isPrivate, pinCode.takeIf { isPrivate }))
                    }
                }
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(16.dp).padding(end = 4.dp), strokeWidth = 2.dp)
                Text(stringResource(when {
                    createState == UiRequestState.Loading -> R.string.voice_room_creating
                    joinState == UiRequestState.Loading -> R.string.voice_room_joining
                    checkingCreatedRoom -> R.string.voice_room_checking_created
                    canRetryCreation -> R.string.voice_room_retry_creation
                    creationUncertain -> R.string.retry
                    createdRoom != null -> R.string.voice_room_join
                    else -> R.string.voice_room_create
                }))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) } }
    )
}

@Preview(name = "Create room · Light", showSystemUi = true)
@Preview(name = "Create room · Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CreateVoiceRoomDialogPreview() {
    SpeproveTheme {
        CreateVoiceRoomDialog(
            createdRoom = null,
            creationUncertain = false,
            checkingCreatedRoom = false,
            creationCheckMessageRes = null,
            createState = UiRequestState.Idle,
            joinState = UiRequestState.Idle,
            joinErrorRes = null,
            onDismiss = {},
            onConfirm = {},
            onCheckCreatedRoom = {},
            onRetryCreation = {}
        )
    }
}

@Preview(name = "Existing room · Light", showSystemUi = true)
@Preview(name = "Existing room · Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ExistingVoiceRoomDialogPreview() {
    SpeproveTheme {
        ExistingVoiceRoomDialog(joining = false, errorRes = null, onDismiss = {}, onJoin = {})
    }
}
