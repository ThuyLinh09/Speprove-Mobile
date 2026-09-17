package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.repository.ForecastRepository
import javax.inject.Inject

class ForecastUseCase @Inject constructor(
    private val repository: ForecastRepository
) {
    suspend fun getListForecast(): List<Forecast> {
        return repository.getListForecast()
    }

    suspend fun getListForecastTopic(forecastId: String): List<ForecastTopic> {
        return repository.getListForecastTopic(forecastId)
    }
}