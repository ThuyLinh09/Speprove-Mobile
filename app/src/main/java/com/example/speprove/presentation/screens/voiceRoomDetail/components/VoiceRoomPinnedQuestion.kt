package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState

@Composable
fun VoiceRoomPinnedQuestion(state: VoiceRoomDetailUiState, onUnpin: () -> Unit) {
    var showDetails by remember { mutableStateOf(false) }
    val question = state.room?.pinnedQuestion
    LaunchedEffect(question == null) { if (question == null) showDetails = false }
    if (question == null) return
    FilledTonalButton(onClick = { showDetails = true }, modifier = Modifier.fillMaxWidth().padding(8.dp),
        shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(12.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.voice_room_question_pinned_part, question.part),
                style = MaterialTheme.typography.labelLarge)
            Text(question.content, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (showDetails) AlertDialog(onDismissRequest = { showDetails = false },
        title = { Text(stringResource(R.string.voice_room_question_pinned_part, question.part)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOfNotNull(question.topicName, question.category, question.parentContent).forEach {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(question.content, style = MaterialTheme.typography.bodyLarge)
                question.bulletPoints.forEach { Text("• $it") }
                state.pinErrorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = { showDetails = false }) { Text(stringResource(R.string.close)) } },
        dismissButton = {
            if (state.canPinQuestions) TextButton(onClick = onUnpin, enabled = state.pinState != UiRequestState.Loading) {
                Text(stringResource(if (state.pinState == UiRequestState.Loading) R.string.voice_room_question_updating
                    else R.string.voice_room_question_unpin))
            }
        })
}
