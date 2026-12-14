package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailTab
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState

@Composable
internal fun VoiceRoomPinnedQuestion(
    state: VoiceRoomDetailUiState,
    onUnpin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val question = state.room?.pinnedQuestion ?: return
    var showDetails by remember(question.questionId) { mutableStateOf(false) }
    val compact = state.selectedTab != VoiceRoomDetailTab.ROOM
    val colors = MaterialTheme.colorScheme
    val title = stringResource(R.string.voice_room_question_pinned_part, question.part)
    Surface(
        onClick = { showDetails = true },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (compact) colors.surfaceContainerLowest else colors.primaryContainer
    ) {
        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (compact) Icon(Icons.Default.PushPin, title, Modifier.size(18.dp), tint = colors.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!compact) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.PushPin, null, Modifier.size(16.dp), tint = colors.primary)
                        Text(title, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    }
                }
                Text(question.content, maxLines = if (compact) 1 else 4, overflow = TextOverflow.Ellipsis,
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.voice_room_question_detail))
        }
    }
    if (showDetails) AlertDialog(onDismissRequest = { showDetails = false },
        modifier = VoiceRoomDialogModifier,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text(title) },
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
