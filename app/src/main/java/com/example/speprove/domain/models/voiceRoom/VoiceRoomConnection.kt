package com.example.speprove.domain.models.voiceRoom

data class VoiceRoomConnection(
    val room: VoiceRoom,
    val token: String,
    val serverUrl: String,
    val expiresAtEpochSeconds: Long?
)
