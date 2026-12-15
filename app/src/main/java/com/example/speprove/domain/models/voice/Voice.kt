package com.example.speprove.domain.models.voice

data class Voice(
    val id: String,
    val name: String,
    val gender: Int,
    val locale: String,
    val isDefault: Boolean
) {
    val displayName: String
        get() = listOf(name, locale).filter { it.isNotBlank() }.joinToString(" - ")
}

fun List<Voice>.defaultVoiceId(): String? = firstOrNull { it.isDefault }?.id ?: firstOrNull()?.id