package com.example.speprove.presentation.screens.voiceRoomDetail.components

import android.content.res.Configuration
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioParticipant
import com.example.speprove.data.audio.VoiceRoomAudioState
import com.example.speprove.data.audio.VoiceRoomAudioStatus
import com.example.speprove.data.audio.VoiceRoomDisconnectReason
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Topic
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.voiceRoom.*
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.components.valley
import com.example.speprove.presentation.common.components.voiceRoom.labelRes
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailTab
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomStudyState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomMemberAction
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomQuestionSelection
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomQuestionsUiState
import com.example.speprove.presentation.screens.voiceRoomDetail.avatarOf
import com.example.speprove.presentation.ui.theme.DialogMargin
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

internal val VoiceRoomDialogModifier = Modifier.padding(horizontal = DialogMargin).widthIn(max = 560.dp).fillMaxWidth()

@Composable
internal fun VoiceRoomLayout(
    state: VoiceRoomDetailUiState,
    onBack: () -> Unit,
    onSelectTab: (VoiceRoomDetailTab) -> Unit,
    onInvite: (() -> Unit)?,
    onRoomSettings: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    onOpenPinnedQuestion: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetryRoomSync: () -> Unit,
    onRetry: () -> Unit,
    onHostAction: (VoiceRoomMemberAction, String) -> Unit,
    onMicrophoneClick: () -> Unit,
    onAudioClick: () -> Unit,
    permissionPending: Boolean,
    onLeave: () -> Unit,
    onMemberClick: (String) -> Unit = {},
    questionsPanel: @Composable () -> Unit
) {
    val room = state.room
    val panelOpen = state.selectedTab != VoiceRoomDetailTab.ROOM
    val showPinNotice = state.pinNoticeId != null && state.canInteract && room?.pinnedQuestion != null
    val savedPanels = rememberSaveableStateHolder()
    Surface(Modifier.fillMaxSize().valley(), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
        Column(Modifier.safeDrawingPadding()) {
            Box(Modifier.weight(1f)) {
                Column(if (panelOpen) Modifier.fillMaxWidth().fillMaxHeight(RoomPreviewFraction)
                    .clearAndSetSemantics {} else Modifier.fillMaxSize()) {
                    RoomHeader(state, onBack, onInvite, onRoomSettings)
                    if (room == null) {
                        ListStateMessage(stringResource(R.string.voice_room_session_missing), stringResource(R.string.back), onBack)
                    } else {
                        VoiceRoomDetailBody(
                            state, room, onRetryRoomSync, onHostAction, onOpenPinnedQuestion, onMemberClick
                        )
                    }
                }
                if (room != null && panelOpen) {
                    val chat = state.selectedTab == VoiceRoomDetailTab.CHAT
                    VoiceRoomSheet(
                        title = stringResource(if (chat) R.string.voice_room_chat_tab else R.string.voice_room_questions_tab),
                        onDismiss = { onSelectTab(VoiceRoomDetailTab.ROOM) }
                    ) {
                        if (chat && room.pinnedQuestion != null) {
                            VoiceRoomPinnedQuestion(state, onOpenPinnedQuestion, Modifier.padding(horizontal = ScreenHorizontalPadding))
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            savedPanels.SaveableStateProvider(state.selectedTab.name) {
                                if (chat) VoiceRoomChatPanel(state, onRetryRoomSync)
                                else questionsPanel()
                            }
                            if (showPinNotice) PinnedQuestionSnackbar()
                        }
                        if (chat) {
                            Surface(color = MaterialTheme.colorScheme.surfaceBright) {
                                VoiceRoomChatComposer(state, onDraftChange, onSend)
                            }
                        }
                    }
                } else if (showPinNotice) {
                    PinnedQuestionSnackbar()
                }
            }
            if (room != null) {
                AudioNotices(state, onRetry, onOpenSettings)
                if (!panelOpen) RoomTools(state.unreadChatCount, onSelectTab)
                Surface(color = MaterialTheme.colorScheme.surfaceBright) {
                    VoiceRoomAudioControls(state, permissionPending, onMicrophoneClick, onAudioClick, onLeave)
                }
            }
        }
    }
}

@Composable
private fun RoomTools(unread: Int, onSelectTab: (VoiceRoomDetailTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = ScreenHorizontalPadding, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(VoiceRoomDetailTab.QUESTIONS, VoiceRoomDetailTab.CHAT).forEach { tab ->
            val chat = tab == VoiceRoomDetailTab.CHAT
            Surface(
                onClick = { onSelectTab(tab) },
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceBright,
                border = cardBorder()
            ) {
                Row(Modifier.heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (chat) Icons.Outlined.ChatBubbleOutline else Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
                    Text(stringResource(if (chat) R.string.voice_room_chat_tab else R.string.voice_room_questions_tab),
                        modifier = Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center)
                    if (chat && unread > 0) {
                        Badge { Text(if (unread > 99) "99+" else unread.toString()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomHeader(
    state: VoiceRoomDetailUiState,
    onBack: () -> Unit,
    onInvite: (() -> Unit)?,
    onRoomSettings: () -> Unit
) {
    val room = state.room
    val colors = MaterialTheme.colorScheme
    Surface(color = Color.Transparent, contentColor = colors.onSurface) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
            }
            var expanded by remember(room?.title) { mutableStateOf(false) }
            var truncated by remember(room?.title) { mutableStateOf(false) }
            Column(Modifier.weight(1f).clickable(enabled = truncated || expanded) { expanded = !expanded }
                .padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(room?.title ?: stringResource(R.string.voice_room_title),
                    style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    maxLines = if (expanded) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis,
                    onTextLayout = { truncated = it.hasVisualOverflow })
                if (room != null) {
                    Text("${stringResource(room.topicType.labelRes())} · ${stringResource(room.level.labelRes())}",
                        style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
            if (onInvite != null) {
                IconButton(onClick = onInvite, enabled = state.canInteract) {
                    Icon(Icons.Default.PersonAdd, stringResource(R.string.voice_room_invite_title), tint = colors.onSurfaceVariant)
                }
            }
            if (state.isHost) {
                IconButton(onClick = onRoomSettings, enabled = state.canManageRoom) {
                    Icon(Icons.Default.Settings, stringResource(R.string.voice_room_settings), tint = colors.onSurfaceVariant)
                }
            } else if (onInvite == null) Spacer(Modifier.size(48.dp))
        }
    }
}

@Composable
private fun AudioNotices(state: VoiceRoomDetailUiState, onRetry: () -> Unit, onOpenSettings: (() -> Unit)?) {
    val audio = state.audio
    val connected = audio.status == VoiceRoomAudioStatus.CONNECTED
    if (connected && state.canUseMicrophone && !audio.playbackFailed && state.microphoneErrorRes == null) return
    Column(Modifier.fillMaxWidth().heightIn(max = 124.dp).verticalScroll(rememberScrollState())
        .padding(horizontal = ScreenHorizontalPadding, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!connected && audio.status != VoiceRoomAudioStatus.DISCONNECTED && state.leaveState != UiRequestState.Loading) {
            Text(stringResource(if (audio.status == VoiceRoomAudioStatus.RECONNECTING)
                R.string.voice_room_reconnecting else R.string.voice_room_connecting),
                style = MaterialTheme.typography.bodySmall)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        if (audio.status == VoiceRoomAudioStatus.DISCONNECTED) {
            val retryAllowed = audio.disconnectReason == VoiceRoomDisconnectReason.CONNECTION_FAILED ||
                audio.disconnectReason == VoiceRoomDisconnectReason.CONNECTION_LOST
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(when (audio.disconnectReason) {
                    VoiceRoomDisconnectReason.ROOM_CLOSED -> R.string.voice_room_closed
                    VoiceRoomDisconnectReason.REMOVED -> R.string.voice_room_removed
                    VoiceRoomDisconnectReason.DUPLICATE_IDENTITY -> R.string.voice_room_duplicate_connection
                    else -> R.string.voice_room_connection_failed
                }), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error)
                if (retryAllowed) TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
        }
        if (connected) {
            if (!state.canUseMicrophone && state.microphoneErrorRes != R.string.voice_room_microphone_restricted) {
                Text(stringResource(R.string.voice_room_microphone_restricted),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (audio.playbackFailed) Text(stringResource(R.string.voice_room_playback_failed),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        state.microphoneErrorRes?.let { message ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(message), Modifier.weight(1f), color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
                if (onOpenSettings != null) {
                    TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.voice_room_open_settings)) }
                }
            }
        }
    }
}

@Composable
private fun VoiceRoomDetailBody(
    state: VoiceRoomDetailUiState,
    room: VoiceRoom,
    onRetryRoomSync: () -> Unit,
    onHostAction: (VoiceRoomMemberAction, String) -> Unit,
    onOpenPinnedQuestion: () -> Unit,
    onMemberClick: (String) -> Unit
) {
    val audio = state.audio
    val roomScroll = rememberScrollState()
    if (state.selectedTab != VoiceRoomDetailTab.ROOM) {
        val members = audio.participants
        val visible = if (members.size <= 3) members else members.sortedByDescending { it.isSpeaking }.take(3)
        Row(Modifier.fillMaxSize().padding(horizontal = ScreenHorizontalPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            visible.forEach { member ->
                ParticipantTile(member, room, state, onHostAction, onMemberClick, Modifier.weight(1f).widthIn(max = 176.dp))
            }
            if (members.size > visible.size) {
                Text("+${members.size - visible.size}", style = MaterialTheme.typography.labelMedium)
            }
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(roomScroll).padding(horizontal = ScreenHorizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.hostBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.hostMessageRes?.let {
            Text(stringResource(it), style = MaterialTheme.typography.bodySmall,
                color = if (state.hostActionState is UiRequestState.Error) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary)
        }
        if (state.realtimeState is UiRequestState.Error || state.roomUpdateState is UiRequestState.Error) {
            ListStateMessage(
                message = stringResource(if (state.realtimeState is UiRequestState.Error)
                    R.string.voice_room_sync_offline else R.string.voice_room_update_failed),
                actionLabel = stringResource(R.string.retry), onAction = onRetryRoomSync
            )
        }
        VoiceRoomPinnedQuestion(state, onOpenPinnedQuestion)
        room.welcomeMessage?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.extendedColors.path.leaf)
        }
        if (audio.participants.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.voice_room_connected_count, audio.participants.size),
                    modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (audio.status == VoiceRoomAudioStatus.CONNECTED) {
                    Text(stringResource(R.string.voice_room_connected), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                audio.participants.chunked(2).forEach { participants ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        participants.forEach { participant ->
                            key(participant.id) {
                                ParticipantTile(
                                    participant, room, state, onHostAction, onMemberClick,
                                    Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                        if (participants.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ParticipantTile(
    participant: VoiceRoomAudioParticipant,
    room: VoiceRoom,
    state: VoiceRoomDetailUiState,
    onHostAction: (VoiceRoomMemberAction, String) -> Unit,
    onMemberClick: (String) -> Unit,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val name = participant.name.ifBlank { stringResource(R.string.voice_room_participant) }
    val isHost = participant.id == room.host.id
    val compact = state.selectedTab != VoiceRoomDetailTab.ROOM
    val avatar = room.avatarOf(participant.id)
    val openMember = Modifier.clickable(
        enabled = !compact && participant.id.isNotBlank(),
        onClickLabel = stringResource(R.string.voice_room_view_introduction),
        role = Role.Button
    ) { onMemberClick(participant.id) }
    Surface(modifier, shape = MaterialTheme.shapes.large, color = colors.surfaceBright, border = cardBorder()) {
        Box {
            Column(openMember.then(if (compact) Modifier.fillMaxWidth() else Modifier.fillMaxSize()).padding(horizontal = 8.dp, vertical = if (compact) 8.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box {
                    val ring = if (participant.isSpeaking) colors.primary else colors.surfaceContainerHigh
                    Box(Modifier.size(if (compact) 52.dp else 64.dp).border(2.dp, ring, CircleShape).padding(4.dp)
                        .clip(CircleShape), contentAlignment = Alignment.Center) {
                        Surface(Modifier.fillMaxSize(), color = colors.primaryContainer) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(name.trim().take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
                                if (!LocalInspectionMode.current && !avatar.isNullOrBlank()) {
                                    AsyncImage(avatar, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                }
                            }
                        }
                    }
                    Surface(Modifier.align(Alignment.BottomEnd), shape = CircleShape,
                        color = if (participant.isSpeaking) colors.primary else colors.surfaceContainerHigh) {
                        val (icon, label) = when {
                            participant.isSpeaking -> Icons.Default.GraphicEq to R.string.voice_room_speaking
                            participant.microphoneEnabled -> Icons.Default.Mic to R.string.voice_room_mic_enabled
                            else -> Icons.Default.MicOff to R.string.voice_room_mic_disabled
                        }
                        Icon(icon, stringResource(label), Modifier.padding(4.dp).size(16.dp))
                    }
                }
                Text(if (participant.isLocal) stringResource(R.string.voice_room_you, name) else name,
                    style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (isHost && !compact) Text(stringResource(R.string.voice_room_host),
                    style = MaterialTheme.typography.labelSmall, color = colors.primary)
            }
            if (!compact && state.isHost && !participant.isLocal && !isHost && participant.id.isNotBlank()) {
                Box(Modifier.align(Alignment.TopEnd)) {
                    VoiceRoomParticipantMenu(enabled = state.canManageRoom) { onHostAction(it, participant.id) }
                }
            }
        }
    }
}

@Preview(name = "Room · Light", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Room · Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoiceRoomDetailPreview() = RoomPanelPreview(VoiceRoomDetailTab.ROOM)

@Preview(name = "Questions · Light", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Questions · Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoiceRoomQuestionsPreview() = RoomPanelPreview(VoiceRoomDetailTab.QUESTIONS)

@Preview(name = "Question list · Light", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Question list · Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoiceRoomQuestionListPreview() = RoomPanelPreview(VoiceRoomDetailTab.QUESTIONS, showQuestions = true)

@Preview(name = "Chat · Light", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Chat · Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoiceRoomChatPreview() = RoomPanelPreview(VoiceRoomDetailTab.CHAT)

@Preview(name = "New pinned question · Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "New pinned question · Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoiceRoomPinNoticePreview() = RoomPanelPreview(VoiceRoomDetailTab.CHAT, showPinNotice = true)

@Composable
private fun RoomPanelPreview(tab: VoiceRoomDetailTab, showQuestions: Boolean = false, showPinNotice: Boolean = false) {
    val firstQuestion = PinnedQuestion("home0", "Where is your hometown?", 1, topicName = "Hometown")
    val room = VoiceRoom(
        id = "1", title = "IELTS Speaking Club",
        topicType = VoiceRoomTopicType.PART_2, level = VoiceRoomLevel.INTERMEDIATE,
        maxParticipants = 4, isPrivate = false, host = VoiceRoomHost("host", "Nguyễn Minh", null),
        status = VoiceRoomStatus.ACTIVE, currentParticipants = 4, members = emptyList(),
        speakingPolicy = VoiceRoomPolicy.ALL, questionPinPolicy = VoiceRoomPolicy.HOST_ONLY,
        pinnedQuestion = if (showQuestions) firstQuestion
            else PinnedQuestion("q1", "Describe a place you visited as a child that you would like to visit again.", 2,
                category = "PLACE", bulletPoints = listOf("Where it is", "Who you went with", "Why you want to go back")),
        createdAt = "2026-12-03T08:00:00Z"
    )
    val state = VoiceRoomDetailUiState(
        pinNoticeId = if (showPinNotice) 1L else null,
        selectedTab = tab, unreadChatCount = if (tab == VoiceRoomDetailTab.CHAT) 0 else 2,
        messageDraft = if (tab == VoiceRoomDetailTab.CHAT) "Mình bắt đầu nhé!" else "",
        chatMessages = listOf(
            VoiceRoomChatMessage("1", "2", "Linh Trần", null, "Mình nói về Đà Lạt được không?", 7200000L),
            VoiceRoomChatMessage("2", "host", "Nguyễn Minh", null, "Được chứ! Bạn có một phút chuẩn bị nhé.", 7260000L),
            VoiceRoomChatMessage("3", "2", "Linh Trần", null, "Mình sẵn sàng rồi.", 7320000L)
        ),
        room = room, localParticipantId = "host", realtimeState = UiRequestState.Success,
        audio = VoiceRoomAudioState(status = VoiceRoomAudioStatus.CONNECTED, canPublish = true, microphoneEnabled = true,
            participants = listOf(
                VoiceRoomAudioParticipant("host", "Nguyễn Minh", true, true, true),
                VoiceRoomAudioParticipant("2", "Linh Trần", false, false, false),
                VoiceRoomAudioParticipant("3", "Hoàng Anh", false, true, false),
                VoiceRoomAudioParticipant("4", "Mai Phương", false, false, false)
            ))
    )

    SpeproveTheme {
        VoiceRoomLayout(
            state = state, onBack = {}, onSelectTab = {}, onInvite = {}, onRoomSettings = {}, onOpenSettings = null,
            onOpenPinnedQuestion = {}, onDraftChange = {}, onSend = {}, onRetryRoomSync = {}, onRetry = {},
            onHostAction = { _, _ -> }, onMicrophoneClick = {}, onAudioClick = {},
            permissionPending = false, onLeave = {}
        ) {
            val topics = listOf("Hometown", "Work or studies", "Books and reading", "Travel").mapIndexed { i, name ->
                ForecastTopic("topic$i", i, Topic("t$i", name, "topic-$i"))
            }
            val selection = VoiceRoomQuestionSelection(
                forecast = Forecast("1", "Forecast Q3 2026", null),
                topic = if (showQuestions) topics.first() else null
            )
            VoiceRoomQuestionsPanel(
                state = VoiceRoomQuestionsUiState(
                    selection = selection,
                    forecastState = UiRequestState.Success,
                    topics = PagedListState(filter = "1", hasLoaded = true, items = topics),
                    questions = PagedListState(filter = selection, hasLoaded = true, items = listOf(
                        firstQuestion.content,
                        "What do you enjoy most about living there?"
                    ).mapIndexed { i, text ->
                        Question("f$i", "home$i", text, part = 1, order = i + 1,
                            category = null, bulletPoints = null, childPart3 = null)
                    })
                ),
                roomState = state, onSearch = {}, onSelectPart = {},
                onSelectTopic = {}, onSelectCategory = {}, onBack = {}, onRetry = {}, onLoadMore = {},
                study = RoomStudyState(), onAudio = {}, onOpenQuestion = {}, onOpenPinnedQuestion = {}, onRetryRoomSync = {}
            )
        }
    }
}
