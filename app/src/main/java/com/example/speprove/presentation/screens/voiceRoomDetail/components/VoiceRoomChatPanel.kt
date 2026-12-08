package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.speprove.R
import com.example.speprove.domain.models.voiceRoom.VoiceRoomChatMessage
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun VoiceRoomChatPanel(
    state: VoiceRoomDetailUiState,
    onRetry: () -> Unit,
    onOpenMicrophoneSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var previousLastKey by rememberSaveable { mutableStateOf<String?>(null) }
    var previousCount by rememberSaveable { mutableIntStateOf(0) }
    var hasNewMessages by rememberSaveable { mutableStateOf(false) }
    val canScrollForward by remember { derivedStateOf { listState.canScrollForward } }
    val last = state.chatMessages.lastOrNull()
    LaunchedEffect(last?.key) {
        if (last != null && last.key != previousLastKey) {
            val visibleLast = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            if (previousCount == 0 || last.senderId == state.localParticipantId || visibleLast >= previousCount - 2) {
                listState.animateScrollToItem(state.chatMessages.lastIndex)
                hasNewMessages = false
            } else hasNewMessages = true
            previousLastKey = last.key
            previousCount = state.chatMessages.size
        }
    }
    LaunchedEffect(canScrollForward) {
        if (!canScrollForward) hasNewMessages = false
    }
    Column(modifier.fillMaxSize()) {
        state.microphoneErrorRes?.let { error ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(error), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error)
                if (onOpenMicrophoneSettings != null) {
                    TextButton(onClick = onOpenMicrophoneSettings) { Text(stringResource(R.string.voice_room_open_settings)) }
                }
            }
        }
        if (state.realtimeState != UiRequestState.Success) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (state.realtimeState is UiRequestState.Error)
                    R.string.voice_room_chat_offline else R.string.voice_room_chat_connecting),
                    modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (state.realtimeState is UiRequestState.Error) {
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
            }
        }
        Text(stringResource(R.string.voice_room_chat_session_hint),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (state.chatMessages.isEmpty()) {
                Text(stringResource(R.string.voice_room_chat_empty), modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            LazyColumn(modifier = Modifier.fillMaxSize(), state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.chatMessages, key = { it.key }) { message ->
                    ChatMessageItem(message, isMine = message.senderId == state.localParticipantId)
                }
            }
            if (hasNewMessages && canScrollForward) {
                FilledTonalButton(onClick = {
                    scope.launch {
                        if (state.chatMessages.isNotEmpty()) listState.animateScrollToItem(state.chatMessages.lastIndex)
                        hasNewMessages = false
                    }
                }, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                    Text(stringResource(R.string.voice_room_chat_new_messages))
                }
            }
        }
    }
}

@Composable
private fun ChatMessageItem(message: VoiceRoomChatMessage, isMine: Boolean) {
    val time = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }
    if (message.isSystem) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.voice_room_chat_system), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                SelectionContainer {
                    Text(message.text, Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top) {
        if (!isMine) {
            Box(Modifier.padding(end = 8.dp).size(30.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                Text(message.senderName.trim().take(1).uppercase().ifBlank { "?" },
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                if (!LocalInspectionMode.current && !message.senderAvatar.isNullOrBlank()) {
                    AsyncImage(model = message.senderAvatar, contentDescription = null,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
        }
        Column(Modifier.weight(1f, fill = false).widthIn(max = 300.dp),
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!isMine) {
                Text(message.senderName.ifBlank { stringResource(R.string.voice_room_participant) },
                    maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(shape = RoundedCornerShape(16.dp),
                color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (isMine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface) {
                SelectionContainer {
                    Text(message.text, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
