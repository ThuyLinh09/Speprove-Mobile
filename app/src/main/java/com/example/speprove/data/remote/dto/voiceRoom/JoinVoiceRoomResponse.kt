package com.example.speprove.data.remote.dto.voiceRoom

data class JoinVoiceRoomResponse(
    val room: VoiceRoomResponse,
    val token: String,
    val serverUrl: String
)
