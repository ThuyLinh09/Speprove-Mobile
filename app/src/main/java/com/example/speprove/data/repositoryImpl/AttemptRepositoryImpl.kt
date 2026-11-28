package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.mapper.attempt.AttemptsMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.attempt.AttemptResponse
import com.example.speprove.data.remote.dto.attempt.CreateAttemptRequest
import com.example.speprove.data.remote.dto.question.AudioUrlResponse
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.repository.AttemptRepository
import com.google.gson.Gson
import retrofit2.Response
import javax.inject.Inject

class AttemptRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): AttemptRepository {
    private fun handleError(response: Response<*>): Nothing {
        val errorBody = response.errorBody()?.string()

        if (errorBody.isNullOrBlank()) {
            throw Exception("Unknown error")
        }

        val apiError = try {
            Gson().fromJson(
                errorBody,
                ApiResponse::class.java
            )
        } catch (e: Exception) {
            throw Exception("Server error")
        }

        throw NetworkExceptionMapper.map(apiError.errorCode)
    }

    override suspend fun createAttempt(request: CreateAttemptRequest): AttemptResponse {
        val response = apiInterface.createAttempt(request)


        if(response.isSuccessful){

            val body = response.body()
                ?: throw Exception("Empty response")
            val attemptData = body.data
                ?: throw Exception("Empty attempt data")
            return attemptData
        }
        handleError(response)
    }

    override suspend fun getListAttempt(forecastQuestionId: String): List<Attempt> {
        val response = apiInterface.getListAttempt(forecastQuestionId)
        if (response.isSuccessful) {
            val body = response.body()
                ?: throw Exception("Empty response")
            val data = body.data
                ?: throw Exception("Empty data")
            return AttemptsMapper.mapList(data)
        }

        handleError(response)
    }

    override suspend fun getAttemptDetail(id: String): Attempt {
        val response = apiInterface.getAttemptDetail(id)
        if (response.isSuccessful) {
            val body = response.body()
                ?: throw Exception("Empty response")
            val data = body.data
                ?: throw Exception("Empty data")
            return AttemptsMapper.toDomain(data)
        }

        handleError(response)
    }

    override suspend fun getWordAudio(
        id: String,
        wordIndex: Int,
        voiceId: String
    ): AudioUrlResponse {
        val response = apiInterface.getWordAudio(id, wordIndex, voiceId)
        if (response.isSuccessful) {
            val body = response.body()
                ?: throw Exception("Empty response")
            val data = body.data
                ?: throw Exception("Empty data")
            return data
        }

        handleError(response)
    }


}