package com.example.speprove.presentation.screens.mockTest

import com.example.speprove.domain.models.voice.Voice
import java.io.File

data class MockTestLobbyUiState(
    val voices: List<Voice> = emptyList(),
    val isLoadingVoices: Boolean = false,
    val selectedVoiceId: String? = null,
    val audioState: AudioState = AudioState.IDLE,
    val recordedAudio: File? = null,
    val recordingProgress: Float = 0f,
    val errorMessage: String? = null,
)
