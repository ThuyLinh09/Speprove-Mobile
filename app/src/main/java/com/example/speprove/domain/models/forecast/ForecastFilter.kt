package com.example.speprove.domain.models.forecast

data class ForecastFilter(
    val year: Int? = null,
    val order: ForecastOrder = ForecastOrder.NEWEST
)

enum class ForecastOrder { NEWEST, OLDEST }
