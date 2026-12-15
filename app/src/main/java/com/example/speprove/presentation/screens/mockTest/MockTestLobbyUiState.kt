package com.example.speprove.presentation.screens.mockTest

import com.example.speprove.domain.models.voice.Voice
import java.io.File

enum class LobbyDeviceAction {
    TEST_MICROPHONE,
    PLAY_VOICE_SAMPLE,
    PLAY_RECORDING
}

data class LobbyDeviceError(val message: String, val retryAction: LobbyDeviceAction)

data class MockTestLobbyUiState(
    val voices: List<Voice> = emptyList(),
    val isLoadingVoices: Boolean = false,
    val selectedVoiceId: String? = null,
    val isLoadingSample: Boolean = false,
    val isMicTesting: Boolean = false,
    val recordedAudio: File? = null,
    val voiceLoadingError: String? = null,
    val deviceError: LobbyDeviceError? = null,
)
