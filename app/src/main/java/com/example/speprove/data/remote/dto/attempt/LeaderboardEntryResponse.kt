package com.example.speprove.data.remote.dto.attempt

import com.example.speprove.domain.models.attempt.AttemptSummary

data class LeaderboardEntryResponse(
    val id: String?,
    val user: User?,
    val scores: AttemptSummary?,
    val audioUrl: String?,
    val transcript: String?,
    val createdAt: String?
) {
    data class User(val fullName: String?, val avatar: String?)
}
