package com.example.speprove.domain.repository

import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import com.example.speprove.domain.models.voiceRoom.VoiceRoomRealtimeEvent
import kotlinx.coroutines.flow.Flow
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPage
import com.example.speprove.domain.params.voiceRoom.SendVoiceRoomMessageParams
import com.example.speprove.domain.params.voiceRoom.CreateVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.GetVoiceRoomsParams
import com.example.speprove.domain.params.voiceRoom.JoinVoiceRoomParams

interface VoiceRoomRepository {
    fun observeLobby(): Flow<VoiceRoomRealtimeEvent>
    fun observeRoom(id: String): Flow<VoiceRoomRealtimeEvent>

    suspend fun sendMessage(id: String, params: SendVoiceRoomMessageParams)

    suspend fun getActiveRooms(params: GetVoiceRoomsParams): VoiceRoomPage
    suspend fun getRoom(id: String): VoiceRoom
    suspend fun createRoom(params: CreateVoiceRoomParams): VoiceRoom
    suspend fun joinRoom(id: String, params: JoinVoiceRoomParams): VoiceRoomConnection
    suspend fun leaveRoom(id: String)
}
