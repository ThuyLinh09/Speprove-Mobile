package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.pagination.PaginationMapper
import com.example.speprove.data.mapper.voiceRoom.VoiceRoomMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPage
import com.example.speprove.domain.params.voiceRoom.GetVoiceRoomsParams
import com.example.speprove.domain.repository.VoiceRoomRepository
import javax.inject.Inject

class VoiceRoomRepositoryImpl @Inject constructor(private val api: ApiInterface) : VoiceRoomRepository {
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
}
