package com.example.speprove.domain.useCases.attempt

import com.example.speprove.domain.api.attempt.AttemptResponse
import com.example.speprove.domain.api.attempt.CreateAttemptRequest
import com.example.speprove.domain.models.file.AudioPurpose
import com.example.speprove.domain.models.forecast.SpeakingSessionMode
import com.example.speprove.domain.repository.AttemptRepository
import com.example.speprove.domain.repository.FileRepository
import java.io.File
import javax.inject.Inject

class SubmitAudioUseCase @Inject constructor(
    private val fileRepository: FileRepository,
    private val attemptRepository: AttemptRepository
) {
    suspend operator fun invoke(
        audioFile: File,
        purpose: AudioPurpose,
        forecastQuestionId: String,
        mode: SpeakingSessionMode
    ): AttemptResponse{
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
}