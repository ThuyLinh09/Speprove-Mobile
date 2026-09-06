package com.example.speprove.domain.useCases.forecast

import com.example.speprove.domain.api.forecast.AudioUrlResponse
import com.example.speprove.domain.repository.ForecastRepository
import javax.inject.Inject

class AudioUrlUseCase @Inject constructor(
    private val repository: ForecastRepository
) {
    suspend operator fun invoke(questionId: String, voiceId: String): AudioUrlResponse{
        return repository.getAudioUrl(questionId, voiceId)
    }
}