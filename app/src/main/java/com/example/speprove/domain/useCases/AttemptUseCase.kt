package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.file.FilePurpose
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.repository.AttemptRepository
import com.example.speprove.domain.repository.FileRepository
import java.io.File
import javax.inject.Inject

class AttemptUseCase @Inject constructor(
    private val fileRepository: FileRepository,
    private val attemptRepository: AttemptRepository
) {
    suspend fun uploadAudio(audioFile: File): String =
        fileRepository.uploadFile(audioFile, FilePurpose.SPEAKING_AUDIO)

    suspend fun createAttempt(params: CreateAttemptParams): String =
        attemptRepository.createAttempt(params)

    suspend fun getListAttempt(
        forecastQuestionId: String,
        page: Int,
        limit: Int
    ): Page<Attempt> = attemptRepository.getListAttempt(forecastQuestionId, page, limit)

    suspend fun getAttemptDetail(id: String): Attempt = attemptRepository.getAttemptDetail(id)

    suspend fun getWordAudio(id: String, wordIndex: Int, voiceId: String): String =
        attemptRepository.getWordAudio(id, wordIndex, voiceId)
}
