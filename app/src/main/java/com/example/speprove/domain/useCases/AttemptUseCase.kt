package com.example.speprove.domain.useCases

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.LeaderboardEntry
import com.example.speprove.domain.models.file.FilePurpose
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.params.attempt.ShareAttemptParams
import com.example.speprove.domain.repository.AccountRepository
import com.example.speprove.domain.repository.AttemptRepository
import com.example.speprove.domain.repository.FileRepository
import java.io.File
import javax.inject.Inject

class AttemptUseCase @Inject constructor(
    private val fileRepository: FileRepository,
    private val attemptRepository: AttemptRepository,
    private val accountRepository: AccountRepository
) {
    suspend fun requireSufficientBalance(question: Question) {
        val cost = question.practiceCreditCost ?: throw AppException.InvalidServerResponse
        if (accountRepository.getProfile().balance < cost) {
            throw AppException.InsufficientBalance
        }
    }

    suspend fun uploadAudio(audioFile: File): String =
        fileRepository.uploadFile(audioFile, FilePurpose.SPEAKING_AUDIO)

    suspend fun createAttempt(params: CreateAttemptParams): String =
        attemptRepository.createAttempt(params)

    suspend fun getListAttempt(
        questionId: String,
        page: Int,
        limit: Int
    ): Page<Attempt> = attemptRepository.getListAttempt(questionId, page, limit)

    suspend fun getLeaderboard(questionId: String, band: Int): List<LeaderboardEntry> =
        attemptRepository.getLeaderboard(questionId, band)

    suspend fun shareAttempt(id: String, params: ShareAttemptParams): Attempt =
        attemptRepository.shareAttempt(id, params)

    suspend fun getAttemptDetail(id: String): Attempt = attemptRepository.getAttemptDetail(id)

    suspend fun getWordAudio(id: String, wordIndex: Int, voiceId: String): String =
        attemptRepository.getWordAudio(id, wordIndex, voiceId)
}
