package com.example.speprove.domain.models.attempt

data class AttemptScores(
    val overall: Double?,
    val fluency: Double?,
    val pronunciation: Double?,
    val lexical: Double?,
    val grammar: Double?
)