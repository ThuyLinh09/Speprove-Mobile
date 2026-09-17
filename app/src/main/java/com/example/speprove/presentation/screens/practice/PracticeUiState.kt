package com.example.speprove.presentation.screens.practice

import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.domain.models.suggestion.VocabularySuggestion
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

    // Suggestion
    val vocabularySuggestions: List<VocabularySuggestion> = emptyList(),

    // Loading
    val practiceState: UiRequestState = UiRequestState.Idle,
    val submitAudioState: UiRequestState = UiRequestState.Idle,
    val vocabularySuggestionState: UiRequestState = UiRequestState.Idle
)