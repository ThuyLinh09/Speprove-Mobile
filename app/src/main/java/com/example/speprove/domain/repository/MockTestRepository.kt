package com.example.speprove.domain.repository

import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionHistoryPage
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.domain.params.mockTest.CreateNewSessionParams

interface MockTestRepository {
    suspend fun getActiveSpeakingSession(): SpeakingSession?
    suspend fun createNewSession(params: CreateNewSessionParams): SpeakingSession
    suspend fun getCurrentQuestion(id: String): SpeakingSessionQuestion
    suspend fun getSpeakingSessions(page: Int, limit: Int): SpeakingSessionHistoryPage
    suspend fun getSpeakingSessionsByFinishedAt(page: Int, limit: Int): SpeakingSessionHistoryPage
    suspend fun getSpeakingSession(id: String): SpeakingSession
    suspend fun retrySpeakingSession(id: String): SpeakingSession
}
