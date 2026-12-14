package com.example.speprove.data.mapper.voiceRoom

import android.util.Base64
import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.voiceRoom.JoinVoiceRoomResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import org.json.JSONObject

object VoiceRoomConnectionMapper : BaseMapper<JoinVoiceRoomResponse, VoiceRoomConnection> {
    override fun toDomain(response: JoinVoiceRoomResponse): VoiceRoomConnection {
        if (response.token.isBlank() || response.serverUrl.isBlank()) throw AppException.InvalidServerResponse
        return VoiceRoomConnection(
            room = VoiceRoomMapper.toDomain(response.room),
            token = response.token,
            serverUrl = response.serverUrl,
            expiresAtEpochSeconds = tokenExpiry(response.token)
        )
    }

    private fun tokenExpiry(token: String): Long? {
        val payload = token.split('.', limit = 3).getOrNull(1) ?: return null
        return runCatching {
            val json = String(Base64.decode(payload, Base64.URL_SAFE), Charsets.UTF_8)
            JSONObject(json).getLong("exp")
        }.getOrNull()
    }
}
