package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.attempt.AttemptsMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.repository.AttemptRepository
import javax.inject.Inject

class AttemptRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): AttemptRepository {
    override suspend fun createAttempt(params: CreateAttemptParams): String {
        val data = ApiRequest.requireData { apiInterface.createAttempt(params) }
        if (data.id.isNullOrBlank()) throw AppException.InvalidServerResponse
        return data.id
    }

    override suspend fun getListAttempt(forecastQuestionId: String): List<Attempt> {
        val data = ApiRequest.requireData { apiInterface.getListAttempt(forecastQuestionId) }
        return AttemptsMapper.mapList(data)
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
