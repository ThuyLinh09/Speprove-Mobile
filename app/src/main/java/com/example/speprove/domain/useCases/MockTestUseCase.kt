package com.example.speprove.domain.useCases

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.file.FilePurpose
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.params.mockTest.CreateNewSessionParams
import com.example.speprove.domain.repository.AccountRepository
import com.example.speprove.domain.repository.AttemptRepository
import com.example.speprove.domain.repository.FileRepository
import com.example.speprove.domain.repository.MockTestRepository
import java.io.File
import javax.inject.Inject

class MockTestUseCase @Inject constructor(
    private val mockTestRepository: MockTestRepository,
    private val fileRepository: FileRepository,
    private val attemptRepository: AttemptRepository,
    private val accountRepository: AccountRepository
) {
    suspend fun requireSufficientBalance(type: SpeakingSessionType) {
        if (accountRepository.getProfile().balance < type.creditCost) {
            throw AppException.InsufficientBalance
        }
    }

    suspend fun createNewSession(params: CreateNewSessionParams): SpeakingSession =
        mockTestRepository.createNewSession(params)

    suspend fun getCurrentQuestion(sessionId: String): SpeakingSessionQuestion =
        mockTestRepository.getCurrentQuestion(sessionId)

    suspend fun getSpeakingSessions(page: Int, limit: Int): Page<SpeakingSession> =
        mockTestRepository.getSpeakingSessions(page, limit)

    suspend fun getActiveSpeakingSession(): SpeakingSession? =
        mockTestRepository.getActiveSpeakingSession()

    suspend fun getSpeakingSession(id: String): SpeakingSession =
        mockTestRepository.getSpeakingSession(id)

    suspend fun uploadAnswerAudio(audioFile: File): String =
        fileRepository.uploadFile(audioFile, FilePurpose.SPEAKING_AUDIO)

    suspend fun submitAnswer(
        mockTestId: String,
        questionId: String,
        audioFileId: String
    ): String = attemptRepository.createAttempt(
        CreateAttemptParams(
            mockTestId = mockTestId,
            questionId = questionId,
            audioFileId = audioFileId
        )
    )
}
