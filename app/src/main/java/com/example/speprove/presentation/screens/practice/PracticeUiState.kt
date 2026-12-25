package com.example.speprove.presentation.screens.practice

import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.presentation.common.UiRequestState
import java.io.File

data class PracticeUiState(
    // Question
    val detail: PracticeQuestionDetail? = null,
    val detailState: UiRequestState = UiRequestState.Idle,
    val followUps: List<Question>? = null,
    val followUpState: UiRequestState = UiRequestState.Idle,

    val audioUrl: String? = null,
    val questionAudioState: UiRequestState = UiRequestState.Idle,
    val isQuestionVisible: Boolean = false,

    // Audio
    val audioState: AudioState = AudioState.IDLE,
    val balanceCheckState: UiRequestState = UiRequestState.Idle,
    val recordingElapsedSeconds: Int = 0,
    val recordedAudio: File? = null,
    val recordingError: Int? = null,
    val recordedPlaybackError: Int? = null,

    // Suggestion
    val showSuggestionDialog: Boolean = false,
    val vocabularySuggestions: List<VocabularySuggestion> = emptyList(),
    val suggestionVoiceLocale: String? = null,
    val suggestionAudioStates: Map<String, UiRequestState> = emptyMap(),

    // Loading
    val submitAudioState: UiRequestState = UiRequestState.Idle,
    val submitValidationError: Int? = null,
    val submittedQuestionId: String? = null,
    val vocabularySuggestionState: UiRequestState = UiRequestState.Idle
) {
    val selectedQuestion: Question? get() = detail?.question
    val checkingBalance: Boolean get() = balanceCheckState == UiRequestState.Loading
    val balanceCheckError get() = (balanceCheckState as? UiRequestState.Error)?.exception
}
