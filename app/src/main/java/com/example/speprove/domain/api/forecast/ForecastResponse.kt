package com.example.speprove.domain.api.forecast

data class ForecastResponse(
    val id: String,
    val name: String,
    val slug: String,
    val quarter: Int,
    val year: Int,
    val thumbnail: String,
    val description: String,
    val validFrom: String,
    val validTo: String,
    val createAt: String
)