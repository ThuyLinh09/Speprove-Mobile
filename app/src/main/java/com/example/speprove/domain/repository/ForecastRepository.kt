package com.example.speprove.domain.repository

import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastFilter
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.pagination.Page

interface ForecastRepository {
    suspend fun getListForecast(page: Int, limit: Int, search: String, filter: ForecastFilter): Page<Forecast>
    suspend fun getListForecastTopic(forecastId: String, page: Int, limit: Int, search: String): Page<ForecastTopic>
}
