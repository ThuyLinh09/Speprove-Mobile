package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.api.ApiResponse
import com.example.speprove.domain.api.attempt.AttemptResponse
import com.example.speprove.domain.api.attempt.CreateAttemptRequest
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
}