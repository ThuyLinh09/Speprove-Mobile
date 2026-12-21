package com.example.speprove.domain.models.attempt

data class LeaderboardEntry(
    val id: String,
    val fullName: String?,
    val avatar: String?,
    val scores: AttemptSummary,
    val audioUrl: String?,
    val transcript: String?,
    val createdAt: String
)
