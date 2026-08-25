package com.example.speprove.domain.useCases.forecast

import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.repository.ForecastRepository
import javax.inject.Inject

class ForecastTopicsUseCase @Inject constructor(
    private val repository: ForecastRepository
) {
    suspend operator fun invoke(forecastId: String): List<ForecastTopic> {
        return repository.getListForecastTopic(forecastId)
    }
}