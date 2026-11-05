package com.example.speprove.domain.useCases

import com.example.speprove.domain.api.attempt.AttemptResponse
import com.example.speprove.domain.api.attempt.CreateAttemptRequest
import com.example.speprove.domain.api.mockTest.CreateNewSessionRequest
import com.example.speprove.domain.api.mockTest.MockTestQuestionResponse
import com.example.speprove.domain.api.mockTest.SpeakingSessionQuestionResponse
import com.example.speprove.domain.api.mockTest.SpeakingSessionResponse
import com.example.speprove.domain.api.mockTest.SpeakingSessionHistoryPage
import com.example.speprove.domain.models.file.AudioPurpose
import com.example.speprove.domain.models.speakingSession.SpeakingSessionMode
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
    suspend fun createNewSession(createNewSessionRequest: CreateNewSessionRequest): SpeakingSessionResponse {
        return mockTestRepository.createNewSession(createNewSessionRequest)
    }

    suspend fun getCurrentQuestion(sessionId: String): SpeakingSessionQuestionResponse{
        return mockTestRepository.getCurrentQuestion(sessionId)
    }

    suspend fun getSpeakingSessions(page: Int, limit: Int): SpeakingSessionHistoryPage =
        mockTestRepository.getSpeakingSessions(page, limit)

    suspend fun getSpeakingSession(id: String): SpeakingSessionResponse =
        mockTestRepository.getSpeakingSession(id)

    suspend fun retrySpeakingSession(id: String): SpeakingSessionResponse =
        mockTestRepository.retrySpeakingSession(id)

    suspend fun submitAnswer(
        speakingSessionId: String,
        forecastQuestionId: String,
        audioFile: File
    ): AttemptResponse {
        val fileId = fileRepository.uploadAudio(
            audioFile = audioFile,
            purpose = AudioPurpose.MOCK_TEST.value
        )
        return attemptRepository.createAttempt(
            CreateAttemptRequest(
                speakingSessionId = speakingSessionId,
                forecastQuestionId = forecastQuestionId,
                audioFileId = fileId,
                mode = SpeakingSessionMode.MOCK_TEST.value
            )
        )
    }
}
