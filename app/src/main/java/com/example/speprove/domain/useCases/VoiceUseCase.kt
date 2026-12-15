package com.example.speprove.domain.useCases

import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.repository.VoiceRepository
import javax.inject.Inject

class VoiceUseCase @Inject constructor(
    private val repository: VoiceRepository
) {
    suspend fun getPreferredVoiceId(): String = repository.getPreferredVoiceId()

    suspend fun getListVoice(): List<Voice> {
        return repository.getListVoice()
    }

    suspend fun getSampleAudioUrl(voiceId: String): String = repository.getSampleAudioUrl(voiceId)

    suspend fun updateSelectedVoice(params: UpdateSelectedVoiceParams) {
        return repository.updateSelectedVoice(params)
    }
}
