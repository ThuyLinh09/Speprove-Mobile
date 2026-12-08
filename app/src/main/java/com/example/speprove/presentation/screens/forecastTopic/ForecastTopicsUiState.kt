package com.example.speprove.presentation.screens.forecastTopic

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.presentation.common.UiRequestState

data class ForecastTopicsUiState(
    val forecastTopics: List<ForecastTopic> ?= null,
    val forecastId: String?= null,
    val forecastTopicState: UiRequestState = UiRequestState.Idle,
    val search: String = "",
    val hasNext: Boolean = false,
    val loadingMore: Boolean = false,
    val loadMoreError: AppException? = null
)
