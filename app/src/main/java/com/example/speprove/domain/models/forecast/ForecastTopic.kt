package com.example.speprove.domain.models.forecast

import com.example.speprove.domain.models.pagination.Pagination

data class ForecastTopic(
    val id: String,
    val order: Int,
    val topic: Topic
)

data class ForecastTopicPage(val items: List<ForecastTopic>, val pagination: Pagination)
