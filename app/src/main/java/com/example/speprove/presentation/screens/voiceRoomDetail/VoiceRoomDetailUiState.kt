package com.example.speprove.presentation.screens.voiceRoomDetail

import com.example.speprove.data.audio.VoiceRoomAudioState
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.presentation.common.UiRequestState

data class VoiceRoomDetailUiState(
    val room: VoiceRoom? = null,
    val audio: VoiceRoomAudioState = VoiceRoomAudioState(),
    val microphoneState: UiRequestState = UiRequestState.Idle,
    val microphonePermissionGranted: Boolean = false,
    val microphoneErrorRes: Int? = null,
    val leaveState: UiRequestState = UiRequestState.Idle
)
