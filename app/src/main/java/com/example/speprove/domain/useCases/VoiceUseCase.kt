package com.example.speprove.domain.useCases

import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.repository.VoiceRepository
import javax.inject.Inject

class VoiceUseCase @Inject constructor(
    private val repository: VoiceRepository
) {
    private var pronunciationVoices: List<Voice>? = null

    suspend fun getPreferredVoiceId(): String = repository.getPreferredVoiceId()

    suspend fun getPreferredVoiceLocale(): String? {
        val id = getPreferredVoiceId()
        val voices = pronunciationVoices ?: getListVoice().also { pronunciationVoices = it }
        return (voices.firstOrNull { it.id == id } ?: voices.firstOrNull { it.isDefault })?.locale
    }

    suspend fun getListVoice(): List<Voice> = repository.getListVoice()

    suspend fun getSampleAudioUrl(voiceId: String): String = repository.getSampleAudioUrl(voiceId)

    suspend fun updateSelectedVoice(params: UpdateSelectedVoiceParams) =
        repository.updateSelectedVoice(params)
}
