package com.example.speprove.domain.repository
import com.example.speprove.domain.models.account.Introduction

import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.voiceRoom.PinnedQuestion
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import com.example.speprove.domain.models.voiceRoom.VoiceRoomRealtimeEvent
import kotlinx.coroutines.flow.Flow
import com.example.speprove.domain.params.voiceRoom.SendVoiceRoomMessageParams
import com.example.speprove.domain.params.voiceRoom.CreateVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.GetVoiceRoomsParams
import com.example.speprove.domain.params.voiceRoom.JoinVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.PinVoiceRoomQuestionParams
import com.example.speprove.domain.params.voiceRoom.VoiceRoomParticipantParams
import com.example.speprove.domain.params.voiceRoom.UpdateVoiceRoomParams

interface VoiceRoomRepository {
    fun observeLobby(): Flow<VoiceRoomRealtimeEvent>
    fun observeRoom(id: String): Flow<VoiceRoomRealtimeEvent>

    suspend fun sendMessage(id: String, params: SendVoiceRoomMessageParams)

    suspend fun getActiveRooms(params: GetVoiceRoomsParams): Page<VoiceRoom>
    suspend fun getRoom(id: String): VoiceRoom
    suspend fun createRoom(params: CreateVoiceRoomParams): VoiceRoom
    suspend fun updateRoom(id: String, params: UpdateVoiceRoomParams): VoiceRoom
    suspend fun joinRoom(id: String, params: JoinVoiceRoomParams): VoiceRoomConnection
    suspend fun getIntroduction(id: String, userId: String): Introduction
    suspend fun renewInviteCode(id: String): String
    suspend fun leaveRoom(id: String)
    suspend fun closeRoom(id: String)
    suspend fun transferHost(id: String, params: VoiceRoomParticipantParams): VoiceRoom
    suspend fun muteParticipant(id: String, params: VoiceRoomParticipantParams)
    suspend fun unmuteParticipant(id: String, params: VoiceRoomParticipantParams)
    suspend fun kickParticipant(id: String, params: VoiceRoomParticipantParams)
    suspend fun pinQuestion(id: String, params: PinVoiceRoomQuestionParams): PinnedQuestion
    suspend fun unpinQuestion(id: String)
}
