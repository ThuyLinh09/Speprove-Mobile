package com.example.speprove.domain.useCases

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
import com.example.speprove.domain.models.voiceRoom.VoiceRoomChatMessage
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.account.Introduction
import com.example.speprove.domain.repository.VoiceRoomRepository
import javax.inject.Inject

class VoiceRoomUseCase @Inject constructor(private val repository: VoiceRoomRepository) {
    fun observeLobby(): Flow<VoiceRoomRealtimeEvent> = repository.observeLobby()

    fun observeRoom(id: String): Flow<VoiceRoomRealtimeEvent> = repository.observeRoom(id)

    suspend fun sendMessage(id: String, params: SendVoiceRoomMessageParams) {
        val text = params.text.trim()
        if (id.isBlank() || params.id.isBlank() || text.isEmpty() || text.length > VoiceRoomChatMessage.MAX_TEXT_LENGTH) {
            throw AppException.Validation
        }
        repository.sendMessage(id, params.copy(text = text))
    }

    suspend fun getActiveRooms(params: GetVoiceRoomsParams = GetVoiceRoomsParams()): Page<VoiceRoom> =
        repository.getActiveRooms(params)

    suspend fun getRoom(id: String): VoiceRoom = repository.getRoom(id)

    suspend fun createRoom(params: CreateVoiceRoomParams): VoiceRoom = repository.createRoom(params)

    suspend fun updateRoom(id: String, params: UpdateVoiceRoomParams): VoiceRoom =
        repository.updateRoom(id, params)

    suspend fun joinRoom(id: String, params: JoinVoiceRoomParams = JoinVoiceRoomParams()): VoiceRoomConnection =
        repository.joinRoom(id, params)

    suspend fun getIntroduction(id: String, userId: String): Introduction = repository.getIntroduction(id, userId)

    suspend fun renewInviteCode(id: String): String = repository.renewInviteCode(id)

    suspend fun leaveRoom(id: String) = repository.leaveRoom(id)

    suspend fun closeRoom(id: String) = repository.closeRoom(id)

    suspend fun transferHost(id: String, params: VoiceRoomParticipantParams): VoiceRoom =
        repository.transferHost(id, params)

    suspend fun muteParticipant(id: String, params: VoiceRoomParticipantParams) = repository.muteParticipant(id, params)

    suspend fun unmuteParticipant(id: String, params: VoiceRoomParticipantParams) = repository.unmuteParticipant(id, params)

    suspend fun kickParticipant(id: String, params: VoiceRoomParticipantParams) = repository.kickParticipant(id, params)

    suspend fun pinQuestion(id: String, params: PinVoiceRoomQuestionParams): PinnedQuestion =
        repository.pinQuestion(id, params)

    suspend fun unpinQuestion(id: String) = repository.unpinQuestion(id)
}
