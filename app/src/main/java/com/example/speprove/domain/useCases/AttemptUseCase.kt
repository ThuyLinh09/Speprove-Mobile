package com.example.speprove.domain.useCases

import com.example.speprove.domain.api.attempt.AttemptResponse
import com.example.speprove.domain.api.attempt.CreateAttemptRequest
import com.example.speprove.domain.api.question.AudioUrlResponse
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.file.AudioPurpose
import com.example.speprove.domain.models.speakingSession.SpeakingSessionMode
import com.example.speprove.domain.repository.AttemptRepository
import com.example.speprove.domain.repository.FileRepository
import java.io.File
import javax.inject.Inject

class AttemptUseCase @Inject constructor(
    private val fileRepository: FileRepository,
    private val attemptRepository: AttemptRepository
) {
    suspend fun submitAudio(
        audioFile: File,
        purpose: String,
        forecastQuestionId: String,
        mode: String
    ): AttemptResponse {
        val fileId = fileRepository.uploadAudio(
            audioFile = audioFile,
            purpose = purpose
        )

         return attemptRepository.createAttempt(
             CreateAttemptRequest(
                 forecastQuestionId = forecastQuestionId,
                 audioFileId = fileId,
                 mode = mode
             )
        )
    }
    suspend fun submitMockTestAudio(
        audioFile: File,
        purpose: String,
        speakingSessionId: String,
        forecastQuestionId: String,
        mode: String
    ): AttemptResponse {
        val fileId = fileRepository.uploadAudio(
            audioFile = audioFile,
            purpose = purpose
        )

        return attemptRepository.createAttempt(
            CreateAttemptRequest(
                speakingSessionId = speakingSessionId,
                forecastQuestionId = forecastQuestionId,
                audioFileId = fileId,
                mode = mode
            )
        )
    }

    suspend fun getListAttempt(
        forecastQuestionId: String
    ): List<Attempt> {
        return attemptRepository.getListAttempt(
            forecastQuestionId
        )
    }

    suspend fun getAttemptDetail(id: String): Attempt {
        return attemptRepository.getAttemptDetail(id)
    }
    suspend fun getWordAudio(id: String, wordIndex: Int, voiceId: String): AudioUrlResponse {
        return attemptRepository.getWordAudio(id, wordIndex, voiceId)
    }
}