package com.example.speprove.domain.params.voiceRoom

data class SendVoiceRoomMessageParams(
    val id: String,
    val text: String,
    val senderName: String,
    val senderAvatar: String? = null
)
