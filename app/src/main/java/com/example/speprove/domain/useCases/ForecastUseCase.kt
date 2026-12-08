package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.forecast.ForecastPage
import com.example.speprove.domain.models.forecast.ForecastTopicPage
import com.example.speprove.domain.repository.ForecastRepository
import javax.inject.Inject

class ForecastUseCase @Inject constructor(
    private val repository: ForecastRepository
) {
    suspend fun getListForecast(page: Int, limit: Int, search: String): ForecastPage {
        return repository.getListForecast(page, limit, search)
    }

    suspend fun getListForecastTopic(forecastId: String, page: Int, limit: Int, search: String): ForecastTopicPage {
        return repository.getListForecastTopic(forecastId, page, limit, search)
    }
}
