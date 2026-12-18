package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.repository.ForecastRepository
import javax.inject.Inject

class ForecastUseCase @Inject constructor(
    private val repository: ForecastRepository
) {
    suspend fun getListForecast(page: Int, limit: Int, search: String): Page<Forecast> =
        repository.getListForecast(page, limit, search)

    suspend fun getListForecastTopic(
        forecastId: String,
        page: Int,
        limit: Int,
        search: String
    ): Page<ForecastTopic> = repository.getListForecastTopic(forecastId, page, limit, search)
}
