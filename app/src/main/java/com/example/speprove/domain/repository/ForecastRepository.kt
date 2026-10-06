package com.example.speprove.domain.repository

import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic

interface ForecastRepository {
    suspend fun getListForecast(): List<Forecast>
    suspend fun getListForecastTopic(forecastId: String): List<ForecastTopic>
}