package com.example.speprove.presentation.screens.practice

import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.presentation.common.UiRequestState

data class PracticeUiState(
    // Question
    val questions: List<Question> = emptyList(),
    val selectedQuestion: Question ?= null,
    val audioUrl: String ?= null,
    val isQuestionVisible: Boolean = false,

    // Audio
    val audioState: AudioState = AudioState.IDLE,
    val recordedAudioPath: String?=null,
    val recordedAudioPosition: Int = 0,
    val recordedAudioDuration: Int = 0,

    // Loading
    val practiceState: UiRequestState = UiRequestState.Idle
)