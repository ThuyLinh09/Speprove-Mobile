package com.example.speprove.domain.models.forecast

data class Forecast(
    val id: String,
    val name: String,
    val thumbnail: String?,
    val quarter: Int? = null,
    val year: Int? = null,
    val isActive: Boolean = false
)
