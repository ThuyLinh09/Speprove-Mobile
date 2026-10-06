package com.example.speprove.presentation.screens.practice

import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.question.VocabularySuggestion
import com.example.speprove.presentation.common.UiRequestState
import java.io.File

data class PracticeUiState(
    // Question
    val part: Int = 2,
    val questions: List<Question> = emptyList(),
    val selectedQuestion: Question ?= null,
    val selectedPart3Index: Int = 0,


    val audioUrl: String ?= null,
    val isQuestionVisible: Boolean = false,

    // Audio
    val audioState: AudioState = AudioState.IDLE,
    val recordedAudio: File? = null,
    val audioPlayerState: AudioPlayerState = AudioPlayerState(),

    // Suggestion
    val vocabularySuggestions: List<VocabularySuggestion> = emptyList(),

    // Loading
    val practiceState: UiRequestState = UiRequestState.Idle,
    val submitAudioState: UiRequestState = UiRequestState.Idle,
    val vocabularySuggestionState: UiRequestState = UiRequestState.Idle
)