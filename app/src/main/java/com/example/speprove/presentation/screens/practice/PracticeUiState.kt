package com.example.speprove.presentation.screens.practice

import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.pagination.Pagination
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.presentation.common.UiRequestState
import java.io.File

data class PracticeUiState(
    // Question
    val part: Int? = null,
    val questions: List<Question> = emptyList(),
    val questionPagination: Pagination? = null,
    val loadMoreQuestionsState: UiRequestState = UiRequestState.Idle,
    val selectedQuestion: Question? = null,
    val selectedPart3Index: Int = 0,

    val audioUrl: String? = null,
    val questionAudioState: UiRequestState = UiRequestState.Idle,
    val isQuestionVisible: Boolean = false,

    // Audio
    val audioState: AudioState = AudioState.IDLE,
    val recordedAudio: File? = null,
    val recordingError: Int? = null,
    val recordedPlaybackError: Int? = null,

    // Suggestion
    val showSuggestionDialog: Boolean = false,
    val vocabularySuggestions: List<VocabularySuggestion> = emptyList(),
    val suggestionAudioStates: Map<String, UiRequestState> = emptyMap(),

    // Loading
    val practiceState: UiRequestState = UiRequestState.Idle,
    val submitAudioState: UiRequestState = UiRequestState.Idle,
    val submitValidationError: Int? = null,
    val submittedQuestionId: String? = null,
    val vocabularySuggestionState: UiRequestState = UiRequestState.Idle
)
