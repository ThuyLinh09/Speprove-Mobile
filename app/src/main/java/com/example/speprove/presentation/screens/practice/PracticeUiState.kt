package com.example.speprove.presentation.screens.practice

import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.presentation.common.UiRequestState
import java.io.File

data class PracticeUiState(
    // Question
    val questions: List<Question> = emptyList(),
    val selectedQuestion: Question ?= null,
    val audioUrl: String ?= null,
    val isQuestionVisible: Boolean = false,

    // Audio
    val audioState: AudioState = AudioState.IDLE,
    val recordedAudio: File? = null,
    val recordedAudioPosition: Int = 0,
    val recordedAudioDuration: Int = 0,

    // Loading
    val practiceState: UiRequestState = UiRequestState.Idle,
    val submitAudioState: UiRequestState = UiRequestState.Idle
)