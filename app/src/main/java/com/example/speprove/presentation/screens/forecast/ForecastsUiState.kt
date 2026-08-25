package com.example.speprove.presentation.screens.forecast

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.forecast.Forecast

data class ForecastsUiState(
    val forecasts: List<Forecast> ?= null,
    val isLoading: Boolean = false,
    val error: AppException?= null,
    val isGetListForecastSuccess: Boolean = false
)