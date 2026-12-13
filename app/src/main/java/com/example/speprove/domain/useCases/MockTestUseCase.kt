package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.file.AudioPurpose
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionHistoryPage
import com.example.speprove.domain.models.speakingSession.SpeakingSessionMode
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.params.mockTest.CreateNewSessionParams
import com.example.speprove.domain.repository.AttemptRepository
import com.example.speprove.domain.repository.FileRepository
import com.example.speprove.domain.repository.MockTestRepository
import java.io.File
import javax.inject.Inject

class MockTestUseCase @Inject constructor(
    private val mockTestRepository: MockTestRepository,
    private val fileRepository: FileRepository,
    private val attemptRepository: AttemptRepository
) {
    suspend fun createNewSession(params: CreateNewSessionParams): SpeakingSession {
        return mockTestRepository.createNewSession(params)
    }

    suspend fun getCurrentQuestion(sessionId: String): SpeakingSessionQuestion {
        return mockTestRepository.getCurrentQuestion(sessionId)
    }

    suspend fun getSpeakingSessions(page: Int, limit: Int): SpeakingSessionHistoryPage =
        mockTestRepository.getSpeakingSessions(page, limit)

    suspend fun getActiveSpeakingSession(): SpeakingSession? =
        mockTestRepository.getActiveSpeakingSession()

    suspend fun getSpeakingSessionsByFinishedAt(page: Int, limit: Int): SpeakingSessionHistoryPage =
        mockTestRepository.getSpeakingSessionsByFinishedAt(page, limit)

    suspend fun getSpeakingSession(id: String): SpeakingSession =
        mockTestRepository.getSpeakingSession(id)

    suspend fun retrySpeakingSession(id: String): SpeakingSession =
        mockTestRepository.retrySpeakingSession(id)

    suspend fun uploadAnswerAudio(audioFile: File): String =
        fileRepository.uploadAudio(
            audioFile = audioFile,
            purpose = AudioPurpose.MOCK_TEST.value
        )

    suspend fun submitAnswer(
        speakingSessionId: String,
        forecastQuestionId: String,
        audioFileId: String
    ): String {
        return attemptRepository.createAttempt(
            CreateAttemptParams(
                speakingSessionId = speakingSessionId,
                forecastQuestionId = forecastQuestionId,
                audioFileId = audioFileId,
                mode = SpeakingSessionMode.MOCK_TEST.value
            )
        )
    }
}
