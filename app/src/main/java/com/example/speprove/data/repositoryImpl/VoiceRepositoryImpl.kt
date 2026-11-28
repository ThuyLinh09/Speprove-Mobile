package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.mapper.forecast.ForecastsMapper
import com.example.speprove.data.mapper.voice.VoiceMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.voice.UpdateSelectedVoiceRequest
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.repository.VoiceRepository
import com.google.gson.Gson
import retrofit2.Response
import javax.inject.Inject

class VoiceRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): VoiceRepository {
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

    override suspend fun getListVoice(): List<Voice> {
        val response = apiInterface.getListVoice()
        if (response.isSuccessful) {
            val body = response.body()
                ?: throw Exception("Empty response")
            val listData = body.data
                ?: throw Exception("Empty data")
            return VoiceMapper.mapList(listData)
        }

        handleError(response)
    }

    override suspend fun updateSelectedVoice(request: UpdateSelectedVoiceRequest){
        val response = apiInterface.updateSelectedVoice(request)
        if(response.isSuccessful){
            return
        }

        handleError(response)
    }
}