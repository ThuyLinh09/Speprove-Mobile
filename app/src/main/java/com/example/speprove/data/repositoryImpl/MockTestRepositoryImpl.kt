package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.api.ApiResponse
import com.example.speprove.domain.api.mockTest.CreateNewSessionRequest
import com.example.speprove.domain.api.mockTest.MockTestQuestionResponse
import com.example.speprove.domain.api.mockTest.SpeakingSessionQuestionResponse
import com.example.speprove.domain.api.mockTest.SpeakingSessionResponse
import com.example.speprove.domain.repository.MockTestRepository
import com.google.gson.Gson
import retrofit2.Response
import javax.inject.Inject

class MockTestRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
) : MockTestRepository {

    private fun handleError(response: Response<*>): Nothing {
        val errorBody = response.errorBody()?.string()
        if (errorBody.isNullOrBlank()) throw Exception("Unknown error")
        val apiError = try {
            Gson().fromJson(errorBody, ApiResponse::class.java)
        } catch (e: Exception) {
            throw Exception("Server error")
        }
        throw NetworkExceptionMapper.map(apiError.errorCode)
    }

    override suspend fun createNewSession(createNewSessionRequest: CreateNewSessionRequest): SpeakingSessionResponse {
        val response = apiInterface.createNewSession(createNewSessionRequest)
        if (response.isSuccessful) {
            return response.body()?.data ?: throw Exception("Empty response")
        }
        handleError(response)
    }

    override suspend fun getCurrentQuestion(id: String): SpeakingSessionQuestionResponse {
        val response = apiInterface.getCurrentQuestion(id)
        if (response.isSuccessful) {
            return response.body()?.data ?: throw Exception("Empty response")
        }
        handleError(response)
    }
}
