package com.example.speprove.presentation.screens.voiceRoomDetail

import com.example.speprove.data.audio.VoiceRoomAudioState
import com.example.speprove.domain.models.voiceRoom.VoiceRoomChatMessage
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.presentation.common.UiRequestState

enum class VoiceRoomDetailTab { ROOM, CHAT, QUESTIONS }

data class VoiceRoomDetailUiState(
    val room: VoiceRoom? = null,
    val selectedTab: VoiceRoomDetailTab = VoiceRoomDetailTab.ROOM,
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
    val leaveState: UiRequestState = UiRequestState.Idle
) {
    val canPinQuestions: Boolean
        get() = room != null && (localParticipantId == room.host.id || room.questionPinPolicy == VoiceRoomPolicy.ALL) &&
            leaveState != UiRequestState.Loading && leaveState != UiRequestState.Success

    val canSendMessage: Boolean
        get() = realtimeState == UiRequestState.Success && room != null &&
            leaveState != UiRequestState.Loading && leaveState != UiRequestState.Success &&
            chatSendState != UiRequestState.Loading && messageDraft.isNotBlank()

    val canUseMicrophone: Boolean
        get() = audio.canPublish && (localParticipantId == room?.host?.id ||
            (memberCanPublish ?: (room?.speakingPolicy == VoiceRoomPolicy.ALL)))
}
