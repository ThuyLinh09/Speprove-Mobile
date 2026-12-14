package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.attempt.AttemptsMapper
import com.example.speprove.data.mapper.pagination.PaginationMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptPage
import com.example.speprove.domain.models.speakingSession.SpeakingSessionMode
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.repository.AttemptRepository
import javax.inject.Inject

class AttemptRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): AttemptRepository {
    override suspend fun createAttempt(params: CreateAttemptParams): String {
        val data = ApiRequest.requireData {
            val response = apiInterface.createAttempt(params)
            // Duplicate mock answers can carry a generic error code in the response body.
            if (params.mode == SpeakingSessionMode.MOCK_TEST.value && response.code() == 409) {
                response.errorBody()?.close()
                throw AppException.Conflict
            }
            response
        }
        if (data.id.isNullOrBlank()) throw AppException.InvalidServerResponse
        return data.id
    }

    override suspend fun getListAttempt(forecastQuestionId: String, page: Int, limit: Int): AttemptPage {
        val body = ApiRequest.requireBody { apiInterface.getListAttempt(forecastQuestionId, page, limit) }
        val data = body.data ?: throw AppException.InvalidServerResponse
        val meta = body.meta ?: throw AppException.InvalidServerResponse
        return AttemptPage(AttemptsMapper.mapList(data), PaginationMapper.toDomain(meta))
    }

    override suspend fun getAttemptDetail(id: String): Attempt {
        val data = ApiRequest.requireData { apiInterface.getAttemptDetail(id) }
        return AttemptsMapper.toDomain(data)
    }

    override suspend fun getWordAudio(
        id: String,
        wordIndex: Int,
        voiceId: String
    ): String {
        val data = ApiRequest.requireData { apiInterface.getWordAudio(id, wordIndex, voiceId) }
        return data.audioUrl
    }
}
