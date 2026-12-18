package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.attempt.AttemptsMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.repository.AttemptRepository
import javax.inject.Inject

class AttemptRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
) : AttemptRepository {
    override suspend fun createAttempt(params: CreateAttemptParams): String {
        val data = ApiRequest.requireData(mapHttpError = { statusCode, _ ->
            if (statusCode == 409 && params.mockTestId != null) {
                AppException.Conflict
            } else null
        }) {
            apiInterface.createAttempt(idempotencyKey = params.audioFileId, params = params)
        }
        if (data.id.isNullOrBlank() || data.questionId != params.questionId ||
            data.audioFileId != params.audioFileId || data.mockTestId != params.mockTestId
        ) throw AppException.InvalidServerResponse
        return data.id
    }

    override suspend fun getListAttempt(questionId: String, page: Int, limit: Int): Page<Attempt> {
        return ApiRequest.requirePage(AttemptsMapper) {
            apiInterface.getListAttempt(questionId, page, limit)
        }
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
        return ApiRequest.requireAudioUrl { apiInterface.getWordAudio(id, wordIndex, voiceId) }
    }
}
