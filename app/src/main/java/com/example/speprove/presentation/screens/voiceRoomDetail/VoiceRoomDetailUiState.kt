package com.example.speprove.presentation.screens.voiceRoomDetail

import com.example.speprove.data.audio.VoiceRoomAudioState
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.presentation.common.UiRequestState

data class VoiceRoomDetailUiState(
    val room: VoiceRoom? = null,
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
    val canUseMicrophone: Boolean
        get() = audio.canPublish && (localParticipantId == room?.host?.id ||
            (memberCanPublish ?: (room?.speakingPolicy == VoiceRoomPolicy.ALL)))
}
