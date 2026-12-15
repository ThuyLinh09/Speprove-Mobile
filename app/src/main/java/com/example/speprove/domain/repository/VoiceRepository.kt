package com.example.speprove.domain.repository

import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.domain.models.voice.Voice

interface VoiceRepository {
    suspend fun getPreferredVoiceId(): String
    suspend fun getListVoice(): List<Voice>
    suspend fun getSampleAudioUrl(voiceId: String): String
    suspend fun updateSelectedVoice(params: UpdateSelectedVoiceParams)
}
