package com.example.speprove.domain.useCases.forecast

import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.repository.ForecastRepository
import javax.inject.Inject

class ForecastsUseCase @Inject constructor(
    private val repository: ForecastRepository
) {
    suspend operator fun invoke(): List<Forecast> {
        return repository.getListForecast()
    }
}