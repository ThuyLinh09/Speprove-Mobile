package com.example.speprove.data.remote.dto.voice

data class VoiceResponse(
    val id: String,
    val name: String,
    val voiceCode: String,
    val gender: Int,
    val locale: String,
    val sampleAudioUrl: String,
    val isDefault: Boolean
)