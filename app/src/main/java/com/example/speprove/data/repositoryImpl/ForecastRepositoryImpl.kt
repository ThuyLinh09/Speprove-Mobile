package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.mapper.ForecastTopicsMapper
import com.example.speprove.data.mapper.ForecastsMapper
import com.example.speprove.data.mapper.QuestionsMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.api.ApiResponse
import com.example.speprove.domain.api.forecast.AudioUrlResponse
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.domain.repository.ForecastRepository
import com.google.gson.Gson
import retrofit2.Response
import javax.inject.Inject

class ForecastRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): ForecastRepository {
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

    override suspend fun getListForecast(): List<Forecast> {
        val response = apiInterface.getListForecast()
        if (response.isSuccessful) {
            val body = response.body()
                ?: throw Exception("Empty response")
            val listForecastData = body.data
                ?: throw Exception("Empty data")
            return ForecastsMapper.mapList(listForecastData)
        }

        handleError(response)
    }

    override suspend fun getListForecastTopic(forecastId: String): List<ForecastTopic> {
        val response = apiInterface.getListForecastTopic(forecastId)
        if(response.isSuccessful){
            val body = response.body()
                ?: throw Exception("Empty response")
            val listForecastData = body.data
                ?: throw Exception("Empty data")
            return ForecastTopicsMapper.mapList(listForecastData)
        }
        handleError(response)
    }

    override suspend fun getListQuestion(topicId: String): List<Question> {
        val response = apiInterface.getListQuestion(1, topicId)
        if(response.isSuccessful){
            val body = response.body() ?: throw Exception("Empty response")
            val listQuestionData = body.data?.data ?: throw Exception("Empty data")
            return QuestionsMapper.mapList(listQuestionData)
        }

        handleError(response)
    }

    override suspend fun getAudioUrl(questionId: String, voiceId: String): AudioUrlResponse {
        val response = apiInterface.getUrlAudio(questionId, voiceId)

        if(response.isSuccessful){
            val body = response.body() ?: throw Exception("Empty response")
            val audioUrlData = body.data
                ?: throw Exception("Empty data")
            return audioUrlData
        }
        handleError(response)
    }
}