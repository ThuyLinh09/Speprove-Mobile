package com.example.speprove.domain.models.forecast

import com.example.speprove.domain.models.pagination.Pagination

data class Forecast(
    val id: String,
    val name: String,
    val thumbnail: String?,
    val quarter: Int? = null,
    val year: Int? = null,
    val isActive: Boolean = false
)

data class ForecastPage(val items: List<Forecast>, val pagination: Pagination)
