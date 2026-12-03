package com.example.speprove.presentation.screens.voiceRoomDetail

import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.presentation.common.UiRequestState

data class VoiceRoomDetailUiState(
    val room: VoiceRoom? = null,
    val leaveState: UiRequestState = UiRequestState.Idle
)
