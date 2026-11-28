package com.example.speprove.domain.repository

import com.example.speprove.data.remote.dto.mockTest.CreateNewSessionRequest
import com.example.speprove.data.remote.dto.mockTest.SpeakingSessionQuestionResponse
import com.example.speprove.data.remote.dto.mockTest.SpeakingSessionResponse
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionHistoryPage

interface MockTestRepository {
    suspend fun createNewSession(createNewSessionRequest: CreateNewSessionRequest): SpeakingSession
    suspend fun getCurrentQuestion(id: String): SpeakingSessionQuestionResponse
    suspend fun getSpeakingSessions(page: Int, limit: Int): SpeakingSessionHistoryPage
    suspend fun getSpeakingSession(id: String): SpeakingSession
    suspend fun retrySpeakingSession(id: String): SpeakingSession
}
