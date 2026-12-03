package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.voiceRoom.VoiceRoomPage
import com.example.speprove.domain.params.voiceRoom.GetVoiceRoomsParams
import com.example.speprove.domain.repository.VoiceRoomRepository
import javax.inject.Inject

class VoiceRoomUseCase @Inject constructor(private val repository: VoiceRoomRepository) {
    suspend fun getActiveRooms(params: GetVoiceRoomsParams = GetVoiceRoomsParams()): VoiceRoomPage =
        repository.getActiveRooms(params)
}
