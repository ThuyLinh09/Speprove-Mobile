package com.example.speprove.data.mapper.voiceRoom

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.voiceRoom.VoiceRoomChatMessageResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoomChatMessage

object VoiceRoomChatMessageMapper : BaseMapper<VoiceRoomChatMessageResponse, VoiceRoomChatMessage> {
    override fun toDomain(response: VoiceRoomChatMessageResponse): VoiceRoomChatMessage {
        val id = response.id?.takeIf { it.isNotBlank() && it.length <= 256 }
            ?: throw AppException.InvalidServerResponse
        val senderId = response.senderId?.takeIf { it.isNotBlank() && it.length <= 256 }
            ?: throw AppException.InvalidServerResponse
        val text = response.text?.takeIf { it.isNotBlank() && it.length <= VoiceRoomChatMessage.MAX_TEXT_LENGTH }
            ?: throw AppException.InvalidServerResponse
        val timestamp = response.timestamp?.takeIf { it > 0 } ?: throw AppException.InvalidServerResponse
        return VoiceRoomChatMessage(id, senderId, response.senderName.orEmpty().trim().take(100),
            response.senderAvatar?.takeIf { it.isNotBlank() }, text, timestamp)
    }
}
