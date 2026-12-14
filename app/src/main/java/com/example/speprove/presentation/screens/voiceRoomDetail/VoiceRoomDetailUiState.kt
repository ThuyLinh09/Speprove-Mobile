package com.example.speprove.presentation.screens.voiceRoomDetail

import com.example.speprove.data.audio.VoiceRoomAudioState
import com.example.speprove.domain.models.voiceRoom.VoiceRoomChatMessage
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.presentation.common.UiRequestState

enum class VoiceRoomDetailTab { ROOM, CHAT, QUESTIONS }

enum class VoiceRoomHostAction { UPDATE, CLOSE, TRANSFER, MUTE, UNMUTE, KICK }

data class VoiceRoomHostConfirmation(
    val action: VoiceRoomHostAction,
    val participantId: String? = null,
    val participantName: String = ""
)

data class VoiceRoomDetailUiState(
    val room: VoiceRoom? = null,
    val selectedTab: VoiceRoomDetailTab = VoiceRoomDetailTab.ROOM,
    val showRoomSettings: Boolean = false,
    val hostConfirmation: VoiceRoomHostConfirmation? = null,
    val hostAction: VoiceRoomHostAction? = null,
    val hostActionState: UiRequestState = UiRequestState.Idle,
    val hostMessageRes: Int? = null,
    val pinState: UiRequestState = UiRequestState.Idle,
    val pinErrorRes: Int? = null,
    val chatMessages: List<VoiceRoomChatMessage> = emptyList(),
    val messageDraft: String = "",
    val chatSendState: UiRequestState = UiRequestState.Idle,
    val chatErrorRes: Int? = null,
    val unreadChatCount: Int = 0,
    val audio: VoiceRoomAudioState = VoiceRoomAudioState(),
    val realtimeState: UiRequestState = UiRequestState.Idle,
    val roomUpdateState: UiRequestState = UiRequestState.Idle,
    val localParticipantId: String? = null,
    val memberCanPublish: Boolean? = null,
    val microphoneState: UiRequestState = UiRequestState.Idle,
    val microphonePermissionGranted: Boolean = false,
    val microphoneErrorRes: Int? = null,
    val leaveState: UiRequestState = UiRequestState.Idle,
    val exitMessageRes: Int? = null
) {
    val isHost: Boolean get() = room != null && localParticipantId != null && localParticipantId == room.host.id
    val hostBusy: Boolean get() = hostActionState == UiRequestState.Loading
    val closingRoom: Boolean get() = hostBusy && hostAction == VoiceRoomHostAction.CLOSE
    val canManageRoom: Boolean get() = isHost && !hostBusy &&
        leaveState != UiRequestState.Loading && leaveState != UiRequestState.Success

    val canPinQuestions: Boolean
        get() = !closingRoom && room != null && (localParticipantId == room.host.id || room.questionPinPolicy == VoiceRoomPolicy.ALL) &&
            leaveState != UiRequestState.Loading && leaveState != UiRequestState.Success

    val canSendMessage: Boolean
        get() = !closingRoom && realtimeState == UiRequestState.Success && room != null &&
            leaveState != UiRequestState.Loading && leaveState != UiRequestState.Success &&
            chatSendState != UiRequestState.Loading && messageDraft.isNotBlank()

    val canUseMicrophone: Boolean
        get() = audio.canPublish && (localParticipantId == room?.host?.id ||
            (memberCanPublish ?: (room?.speakingPolicy == VoiceRoomPolicy.ALL)))
}
