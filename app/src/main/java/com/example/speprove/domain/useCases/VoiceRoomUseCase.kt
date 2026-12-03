package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import com.example.speprove.domain.models.voiceRoom.VoiceRoomRealtimeEvent
import kotlinx.coroutines.flow.Flow
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPage
import com.example.speprove.domain.params.voiceRoom.CreateVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.GetVoiceRoomsParams
import com.example.speprove.domain.params.voiceRoom.JoinVoiceRoomParams
import com.example.speprove.domain.repository.VoiceRoomRepository
import javax.inject.Inject

class VoiceRoomUseCase @Inject constructor(private val repository: VoiceRoomRepository) {
    fun observeLobby(): Flow<VoiceRoomRealtimeEvent> = repository.observeLobby()

    fun observeRoom(id: String): Flow<VoiceRoomRealtimeEvent> = repository.observeRoom(id)

    suspend fun getActiveRooms(params: GetVoiceRoomsParams = GetVoiceRoomsParams()): VoiceRoomPage =
        repository.getActiveRooms(params)

    suspend fun getRoom(id: String): VoiceRoom = repository.getRoom(id)

    suspend fun createRoom(params: CreateVoiceRoomParams): VoiceRoom = repository.createRoom(params)

    suspend fun joinRoom(id: String, params: JoinVoiceRoomParams = JoinVoiceRoomParams()): VoiceRoomConnection =
        repository.joinRoom(id, params)

    suspend fun leaveRoom(id: String) = repository.leaveRoom(id)
}
