package com.example.speprove.domain.repository

import com.example.speprove.domain.api.mockTest.CreateNewSessionRequest
import com.example.speprove.domain.api.mockTest.MockTestQuestionResponse
import com.example.speprove.domain.api.mockTest.SpeakingSessionQuestionResponse
import com.example.speprove.domain.api.mockTest.SpeakingSessionResponse
import com.example.speprove.domain.api.mockTest.SpeakingSessionHistoryPage

interface MockTestRepository {
    suspend fun createNewSession(createNewSessionRequest: CreateNewSessionRequest): SpeakingSessionResponse
    suspend fun getCurrentQuestion(id: String): SpeakingSessionQuestionResponse
    suspend fun getSpeakingSessions(page: Int, limit: Int): SpeakingSessionHistoryPage
    suspend fun getSpeakingSession(id: String): SpeakingSessionResponse
    suspend fun retrySpeakingSession(id: String): SpeakingSessionResponse
}
