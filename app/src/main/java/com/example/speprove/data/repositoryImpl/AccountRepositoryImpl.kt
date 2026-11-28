package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.mapper.account.AccountMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.account.UpdateProfileRequest
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.repository.AccountRepository
import com.google.gson.Gson
import retrofit2.Response
import javax.inject.Inject

class AccountRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): AccountRepository {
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

    override suspend fun updateProfile(request: UpdateProfileRequest): Account {
        val response = apiInterface.updateProfile(request)
        if (response.isSuccessful) {
            val body = response.body() ?: throw Exception("Empty response")
            val data = body.data ?: throw Exception("Empty data")
            return AccountMapper.toDomain(data)
        }

        handleError(response)
    }

    override suspend fun getProfile(): Account {
        val response = apiInterface.getMyAccount()
        if (response.isSuccessful) {
            val body = response.body() ?: throw Exception("Empty response")
            val data = body.data ?: throw Exception("Empty data")
            return AccountMapper.toDomain(data)
        }

        handleError(response)
    }
}
