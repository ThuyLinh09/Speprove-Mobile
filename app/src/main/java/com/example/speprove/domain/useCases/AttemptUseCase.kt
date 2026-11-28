package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.params.attempt.CreateAttemptParams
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
    ): String {
        val fileId = fileRepository.uploadAudio(
            audioFile = audioFile,
            purpose = purpose
        )

        return attemptRepository.createAttempt(
            CreateAttemptParams(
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
    suspend fun getWordAudio(id: String, wordIndex: Int, voiceId: String): String {
        return attemptRepository.getWordAudio(id, wordIndex, voiceId)
    }
}
