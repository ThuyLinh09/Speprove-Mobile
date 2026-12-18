package com.example.speprove.domain.repository

import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.params.attempt.CreateAttemptParams

interface AttemptRepository {
    suspend fun createAttempt(
        params: CreateAttemptParams
    ): String

    suspend fun getListAttempt(
        forecastQuestionId: String,
        page: Int,
        limit: Int
    ): Page<Attempt>

    suspend fun getAttemptDetail(id: String): Attempt
    suspend fun getWordAudio(id: String, wordIndex: Int, voiceId: String): String
}
