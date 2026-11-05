package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.api.ApiResponse
import com.example.speprove.domain.api.mockTest.CreateNewSessionRequest
import com.example.speprove.domain.api.mockTest.SpeakingSessionQuestionResponse
import com.example.speprove.domain.api.mockTest.SpeakingSessionResponse
import com.example.speprove.domain.api.mockTest.SpeakingSessionHistoryPage
import com.example.speprove.data.remote.query.ListQuery
import java.io.IOException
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

    override suspend fun getSpeakingSessions(page: Int, limit: Int): SpeakingSessionHistoryPage {
        val response = apiInterface.getSpeakingSessions(ListQuery(page = page, limit = limit).toQueryMap())
        if (!response.isSuccessful) handleError(response)

        val body = response.body() ?: throw IOException("Empty response")
        if (!body.success) throw NetworkExceptionMapper.map(body.errorCode)
        return SpeakingSessionHistoryPage(
            items = body.data ?: throw IOException("Empty speaking session data"),
            pagination = body.meta ?: throw IOException("Empty pagination metadata")
        )
    }

    override suspend fun getSpeakingSession(id: String): SpeakingSessionResponse {
        val response = apiInterface.getSpeakingSession(id)
        if (!response.isSuccessful) handleError(response)
        val body = response.body() ?: throw IOException("Empty response")
        if (!body.success) throw NetworkExceptionMapper.map(body.errorCode)
        return body.data ?: throw IOException("Empty speaking session data")
    }

    override suspend fun retrySpeakingSession(id: String): SpeakingSessionResponse {
        val response = apiInterface.retrySpeakingSession(id)
        if (!response.isSuccessful) handleError(response)
        val body = response.body() ?: throw IOException("Empty response")
        if (!body.success) throw NetworkExceptionMapper.map(body.errorCode)
        return body.data ?: throw IOException("Empty speaking session data")
    }
}
