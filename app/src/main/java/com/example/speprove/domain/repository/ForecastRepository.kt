package com.example.speprove.domain.repository

import com.example.speprove.domain.api.question.AudioUrlResponse
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.question.Question
import okhttp3.Response

interface ForecastRepository {
    suspend fun getListForecast(): List<Forecast>
    suspend fun getListForecastTopic(forecastId: String): List<ForecastTopic>
}