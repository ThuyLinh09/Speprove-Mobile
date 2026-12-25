package com.example.speprove.domain.models.forecast

data class Forecast(
    val id: String,
    val name: String,
    val thumbnail: String?,
    val quarter: Int? = null,
    val year: Int? = null,
    val isActive: Boolean = false,
    val description: String? = null,
    val validFrom: String? = null,
    val validTo: String? = null
)

data class ForecastSize(val topics: Int, val cueCards: Int)
