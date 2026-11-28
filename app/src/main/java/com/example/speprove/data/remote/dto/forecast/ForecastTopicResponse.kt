package com.example.speprove.data.remote.dto.forecast

import com.example.speprove.domain.models.forecast.Topic

data class ForecastTopicResponse(
    val id: String,
    val order: Int,
    val topic: TopicResponse
)