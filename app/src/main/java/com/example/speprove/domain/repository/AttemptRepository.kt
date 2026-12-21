package com.example.speprove.domain.repository

import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.LeaderboardEntry
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.params.attempt.ShareAttemptParams

interface AttemptRepository {
    suspend fun createAttempt(
        params: CreateAttemptParams
    ): String

    suspend fun getListAttempt(
        questionId: String,
        page: Int,
        limit: Int
    ): Page<Attempt>

    suspend fun getLeaderboard(questionId: String, band: Int): List<LeaderboardEntry>
    suspend fun shareAttempt(id: String, params: ShareAttemptParams): Attempt
    suspend fun getAttemptDetail(id: String): Attempt
    suspend fun getWordAudio(id: String, wordIndex: Int, voiceId: String): String
}
