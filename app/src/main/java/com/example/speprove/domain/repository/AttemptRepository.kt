package com.example.speprove.domain.repository

import com.example.speprove.domain.api.attempt.AttemptResponse
import com.example.speprove.domain.api.attempt.CreateAttemptRequest

interface AttemptRepository {
    suspend fun createAttempt(
        request: CreateAttemptRequest
    ): AttemptResponse
}