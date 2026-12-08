package com.example.speprove.domain.repository

import com.example.speprove.domain.models.forecast.ForecastPage
import com.example.speprove.domain.models.forecast.ForecastTopicPage

interface ForecastRepository {
    suspend fun getListForecast(page: Int, limit: Int, search: String): ForecastPage
    suspend fun getListForecastTopic(forecastId: String, page: Int, limit: Int, search: String): ForecastTopicPage
}
