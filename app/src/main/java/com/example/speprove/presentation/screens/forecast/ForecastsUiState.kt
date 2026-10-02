package com.example.speprove.presentation.screens.forecast

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.presentation.common.UiRequestState

data class ForecastsUiState(
    val forecasts: List<Forecast> = emptyList(),
    val forecastState: UiRequestState = UiRequestState.Idle,
)