package com.example.speprove.domain.repository

import com.example.speprove.domain.api.attempt.AttemptResponse
import com.example.speprove.domain.api.attempt.CreateAttemptRequest
import com.example.speprove.domain.api.question.AudioUrlResponse
import com.example.speprove.domain.models.attempt.Attempt

interface AttemptRepository {
    suspend fun createAttempt(
        request: CreateAttemptRequest
    ): AttemptResponse

    suspend fun getListAttempt(
        forecastQuestionId: String
    ): List<Attempt>

    suspend fun getAttemptDetail(id: String): Attempt
    suspend fun getWordAudio(id: String, wordIndex: Int, voiceId: String): AudioUrlResponse
}