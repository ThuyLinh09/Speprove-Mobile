package com.example.speprove.domain.models.voiceRoom

data class VoiceRoomChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val senderAvatar: String?,
    val text: String,
    val timestamp: Long
) {
    val isSystem: Boolean get() = senderId == "system"
    val key: String get() = "$senderId:$id"

    companion object {
        const val MAX_TEXT_LENGTH = 500
    }
}
