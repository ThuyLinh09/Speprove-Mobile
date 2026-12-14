package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.pagination.PaginationMapper
import com.example.speprove.data.mapper.voiceRoom.PinnedQuestionMapper
import com.example.speprove.data.mapper.voiceRoom.VoiceRoomConnectionMapper
import com.example.speprove.data.mapper.voiceRoom.VoiceRoomMapper
import com.example.speprove.data.remote.socket.VoiceRoomSocketClient
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.PinnedQuestion
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import com.example.speprove.domain.models.voiceRoom.VoiceRoomRealtimeEvent
import kotlinx.coroutines.flow.Flow
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPage
import com.example.speprove.domain.params.voiceRoom.SendVoiceRoomMessageParams
import com.example.speprove.domain.params.voiceRoom.CreateVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.GetVoiceRoomsParams
import com.example.speprove.domain.params.voiceRoom.JoinVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.PinVoiceRoomQuestionParams
import com.example.speprove.domain.params.voiceRoom.VoiceRoomParticipantParams
import com.example.speprove.domain.params.voiceRoom.UpdateVoiceRoomParams
import com.example.speprove.domain.repository.VoiceRoomRepository
import javax.inject.Inject

class VoiceRoomRepositoryImpl @Inject constructor(
    private val api: ApiInterface,
    private val socketClient: VoiceRoomSocketClient
) : VoiceRoomRepository {
    override fun observeLobby(): Flow<VoiceRoomRealtimeEvent> = socketClient.observeLobby()

    override fun observeRoom(id: String): Flow<VoiceRoomRealtimeEvent> = socketClient.observeRoom(id)

    override suspend fun sendMessage(id: String, params: SendVoiceRoomMessageParams) =
        socketClient.sendMessage(id, params)

    override suspend fun getActiveRooms(params: GetVoiceRoomsParams): VoiceRoomPage {
        val query = ListQuery(page = params.page, limit = params.limit, search = params.search)
            .toQueryMap().toMutableMap().apply {
                params.topicType?.let { put("topicType", it.value) }
                params.level?.let { put("level", it.value) }
            }
        val body = ApiRequest.requireBody { api.getActiveVoiceRooms(query) }
        val data = body.data ?: throw AppException.InvalidServerResponse
        val meta = body.meta ?: throw AppException.InvalidServerResponse
        return VoiceRoomPage(VoiceRoomMapper.mapList(data), PaginationMapper.toDomain(meta))
    }

    override suspend fun getRoom(id: String): VoiceRoom {
        val data = ApiRequest.requireData(mapHttpError = { statusCode, _ ->
            if (statusCode == 404) AppException.NotFound else null
        }) { api.getVoiceRoom(id) }
        return VoiceRoomMapper.toDomain(data)
    }

    override suspend fun createRoom(params: CreateVoiceRoomParams): VoiceRoom {
        val data = ApiRequest.requireData(mapHttpError = { statusCode, message ->
            if (statusCode == 400 && message == ACTIVE_ROOM_EXISTS_MESSAGE) {
                AppException.VoiceRoomAlreadyActive
            } else {
                null
            }
        }) { api.createVoiceRoom(params) }
        return VoiceRoomMapper.toDomain(data.room)
    }

    override suspend fun updateRoom(id: String, params: UpdateVoiceRoomParams): VoiceRoom =
        VoiceRoomMapper.toDomain(ApiRequest.requireData { api.updateVoiceRoom(id, params) })

    override suspend fun joinRoom(id: String, params: JoinVoiceRoomParams): VoiceRoomConnection {
        val data = ApiRequest.requireData(mapHttpError = { statusCode, message ->
            // The backend distinguishes these 403 responses by message.
            when (statusCode) {
                403 -> when {
                    message == "Invalid PIN code" -> AppException.VoiceRoomInvalidPin
                    message?.startsWith("Room is full (") == true -> AppException.VoiceRoomFull
                    else -> AppException.Forbidden
                }
                404 -> AppException.NotFound
                else -> null
            }
        }) { api.joinVoiceRoom(id, params) }
        return VoiceRoomConnectionMapper.toDomain(data)
    }

    override suspend fun leaveRoom(id: String) {
        ApiRequest.requireSuccess { api.leaveVoiceRoom(id) }
    }

    override suspend fun closeRoom(id: String) {
        ApiRequest.requireSuccess { api.closeVoiceRoom(id) }
    }

    override suspend fun transferHost(id: String, params: VoiceRoomParticipantParams): VoiceRoom =
        VoiceRoomMapper.toDomain(ApiRequest.requireData { api.transferVoiceRoomHost(id, params) })

    override suspend fun muteParticipant(id: String, params: VoiceRoomParticipantParams) {
        ApiRequest.requireSuccess { api.muteVoiceRoomParticipant(id, params) }
    }

    override suspend fun unmuteParticipant(id: String, params: VoiceRoomParticipantParams) {
        ApiRequest.requireSuccess { api.unmuteVoiceRoomParticipant(id, params) }
    }

    override suspend fun kickParticipant(id: String, params: VoiceRoomParticipantParams) {
        ApiRequest.requireSuccess { api.kickVoiceRoomParticipant(id, params) }
    }

    override suspend fun pinQuestion(id: String, params: PinVoiceRoomQuestionParams): PinnedQuestion =
        PinnedQuestionMapper.toDomain(ApiRequest.requireData { api.pinVoiceRoomQuestion(id, params) })

    override suspend fun unpinQuestion(id: String) {
        ApiRequest.requireSuccess { api.unpinVoiceRoomQuestion(id) }
    }

    private companion object {
        const val ACTIVE_ROOM_EXISTS_MESSAGE =
            "You already have an active voice room. Please close it before creating a new one."
    }
}
