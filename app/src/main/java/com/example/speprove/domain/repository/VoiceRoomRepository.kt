package com.example.speprove.domain.repository

import com.example.speprove.domain.models.voiceRoom.VoiceRoomPage
import com.example.speprove.domain.params.voiceRoom.GetVoiceRoomsParams

interface VoiceRoomRepository {
    suspend fun getActiveRooms(params: GetVoiceRoomsParams): VoiceRoomPage
}
