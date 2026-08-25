package com.example.speprove.presentation.screens.forecastTopic

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.forecast.ForecastTopic

data class ForecastTopicsUiState(
    val forecastTopics: List<ForecastTopic> ?= null,
    val forecastId: String?= null,
    val isLoading: Boolean = false,
    val error: AppException?= null,
    val isGetListForecastTopicsSuccess: Boolean = false
)