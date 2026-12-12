package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptPage
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.repository.AttemptRepository
import com.example.speprove.domain.repository.FileRepository
import java.io.File
import javax.inject.Inject

class AttemptUseCase @Inject constructor(
    private val fileRepository: FileRepository,
    private val attemptRepository: AttemptRepository
) {
    suspend fun uploadAudio(audioFile: File, purpose: String): String =
        fileRepository.uploadAudio(audioFile = audioFile, purpose = purpose)

    suspend fun createAttempt(params: CreateAttemptParams): String =
        attemptRepository.createAttempt(params)

    suspend fun getListAttempt(
        forecastQuestionId: String,
        page: Int,
        limit: Int
    ): AttemptPage = attemptRepository.getListAttempt(forecastQuestionId, page, limit)

    suspend fun getAttemptDetail(id: String): Attempt {
        return attemptRepository.getAttemptDetail(id)
    }
    suspend fun getWordAudio(id: String, wordIndex: Int, voiceId: String): String {
        return attemptRepository.getWordAudio(id, wordIndex, voiceId)
    }
}
