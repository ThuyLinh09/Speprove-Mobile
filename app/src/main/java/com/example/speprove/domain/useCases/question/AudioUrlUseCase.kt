package com.example.speprove.domain.useCases.question

import com.example.speprove.domain.api.forecast.AudioUrlResponse
import com.example.speprove.domain.repository.ForecastRepository
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class AudioUrlUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend operator fun invoke(questionId: String, voiceId: String): AudioUrlResponse {
        return repository.getAudioUrl(questionId, voiceId)
    }
}