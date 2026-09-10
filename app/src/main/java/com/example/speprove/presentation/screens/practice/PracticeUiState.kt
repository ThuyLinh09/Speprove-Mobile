package com.example.speprove.presentation.screens.practice

import com.example.speprove.domain.models.forecast.Question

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
    val isQuestionLoading: Boolean = false,
    val isGetListQuestionSuccess: Boolean = false
)