package com.example.speprove.domain.repository

import com.example.speprove.data.remote.dto.voice.UpdateSelectedVoiceRequest
import com.example.speprove.domain.models.voice.Voice

interface VoiceRepository {
    suspend fun getListVoice(): List<Voice>
    suspend fun updateSelectedVoice(request: UpdateSelectedVoiceRequest)

}