package com.example.speprove.domain.useCases

import com.example.speprove.data.remote.dto.voice.UpdateSelectedVoiceRequest
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.repository.VoiceRepository
import javax.inject.Inject

class VoiceUseCase @Inject constructor(
    private val repository: VoiceRepository
) {
    suspend fun getListVoice(): List<Voice> {
        return repository.getListVoice()
    }

    suspend fun updateSelectedVoice(request: UpdateSelectedVoiceRequest) {
        return repository.updateSelectedVoice(request)
    }
}