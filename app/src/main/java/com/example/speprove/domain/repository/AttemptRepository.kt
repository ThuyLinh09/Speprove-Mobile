package com.example.speprove.domain.repository

import com.example.speprove.data.remote.dto.attempt.AttemptResponse
import com.example.speprove.data.remote.dto.attempt.CreateAttemptRequest
import com.example.speprove.data.remote.dto.question.AudioUrlResponse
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