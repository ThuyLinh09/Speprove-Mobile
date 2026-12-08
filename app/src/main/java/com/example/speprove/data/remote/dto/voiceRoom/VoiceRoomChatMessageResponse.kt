package com.example.speprove.data.remote.dto.voiceRoom

data class VoiceRoomChatMessageResponse(
    val id: String?,
    val senderId: String?,
    val senderName: String?,
    val senderAvatar: String?,
    val text: String?,
    val timestamp: Long?
)
