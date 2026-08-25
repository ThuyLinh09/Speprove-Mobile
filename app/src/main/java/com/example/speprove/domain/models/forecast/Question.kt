package com.example.speprove.domain.models.forecast

data class Question(
    val id: String,
    val content: String,
    val part: Int,
    val status: Int
)