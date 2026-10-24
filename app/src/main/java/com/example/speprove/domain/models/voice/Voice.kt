package com.example.speprove.domain.models.voice

data class Voice(
    val id: String,
    val name: String,
    val voiceCode: String,
    val gender: Int,
    val locale: String,
    val sampleAudioUrl: String,
    val isDefault: Boolean
) {
    val displayName: String
        get() {

            return listOf(name, locale)
                .filter { it.isNotBlank() }
                .joinToString(" - ")
        }
}