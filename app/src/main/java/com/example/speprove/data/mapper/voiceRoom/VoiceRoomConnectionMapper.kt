package com.example.speprove.data.mapper.voiceRoom

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.voiceRoom.JoinVoiceRoomResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection

object VoiceRoomConnectionMapper : BaseMapper<JoinVoiceRoomResponse, VoiceRoomConnection> {
    override fun toDomain(response: JoinVoiceRoomResponse): VoiceRoomConnection {
        if (response.token.isBlank() || response.serverUrl.isBlank()) throw AppException.InvalidServerResponse
        return VoiceRoomConnection(
            room = VoiceRoomMapper.toDomain(response.room),
            token = response.token,
            serverUrl = response.serverUrl
        )
    }
}
