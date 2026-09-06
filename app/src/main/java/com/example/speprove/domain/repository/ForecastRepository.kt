package com.example.speprove.domain.repository

import com.example.speprove.domain.api.forecast.AudioUrlResponse
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Question
import okhttp3.Response

interface ForecastRepository {
    suspend fun getListForecast(): List<Forecast>
    suspend fun getListForecastTopic(forecastId: String): List<ForecastTopic>
    suspend fun getListQuestion(topicId: String): List<Question>
    suspend fun getAudioUrl(questionId: String, voiceId: String): AudioUrlResponse
}