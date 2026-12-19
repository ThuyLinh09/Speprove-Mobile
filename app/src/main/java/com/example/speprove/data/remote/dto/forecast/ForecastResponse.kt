package com.example.speprove.data.remote.dto.forecast

data class ForecastResponse(
    val id: String,
    val name: String,
    val quarter: Int,
    val year: Int,
    val thumbnail: String?,
    val status: String
)
