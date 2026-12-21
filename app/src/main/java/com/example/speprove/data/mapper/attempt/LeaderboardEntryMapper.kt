package com.example.speprove.data.mapper.attempt

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.attempt.LeaderboardEntryResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.LeaderboardEntry

object LeaderboardEntryMapper : BaseMapper<LeaderboardEntryResponse, LeaderboardEntry> {
    override fun toDomain(response: LeaderboardEntryResponse) = LeaderboardEntry(
        id = response.id?.takeIf { it.isNotBlank() } ?: throw AppException.InvalidServerResponse,
        fullName = response.user?.fullName?.trim()?.takeIf { it.isNotEmpty() },
        avatar = response.user?.avatar,
        scores = response.scores ?: throw AppException.InvalidServerResponse,
        audioUrl = response.audioUrl?.takeIf { it.isNotBlank() },
        transcript = response.transcript?.trim()?.takeIf { it.isNotEmpty() },
        createdAt = response.createdAt.orEmpty()
    )
}
