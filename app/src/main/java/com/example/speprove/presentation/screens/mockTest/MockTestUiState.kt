package com.example.speprove.presentation.screens.mockTest

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.MockTestQuestion
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.presentation.common.UiRequestState

enum class MockTestPhase {
    LOBBY,
    FETCHING,
    EXAMINER_SPEAKING_INSTRUCTION,
    EXAMINER_SPEAKING_QUESTION,
    PREP,
    TRANSITION,
    USER_SPEAKING,
    SUBMITTING,
    DONE,
    FAILED
}

enum class QuestionReplay { AVAILABLE, PLAYING, USED, FAILED }

enum class MockTestRecordingStatus {
    UNAVAILABLE,
    TEMPORARY,
    SAVED,
    UPLOADED_AND_SAVED,
    UPLOADED;

    val canSubmit: Boolean get() = this != UNAVAILABLE
}

sealed interface SessionCreationRecovery {
    data object CheckAgain : SessionCreationRecovery
    data object NoMatchingSession : SessionCreationRecovery
    data class Resume(val sessionId: String) : SessionCreationRecovery
}

data class MockTestUiState(
    val phase: MockTestPhase = MockTestPhase.LOBBY,
    val response: SpeakingSessionQuestion? = null,
    val question: MockTestQuestion? = null,
    val replay: QuestionReplay = QuestionReplay.AVAILABLE,
    val remainingSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val notes: String = "",
    val isRecording: Boolean = false,
    val answerExpired: Boolean = false,
    val recordingStatus: MockTestRecordingStatus = MockTestRecordingStatus.UNAVAILABLE,
    val errorMessage: String? = null,
    val submitError: String? = null,
    val sessionId: String? = null,
    val createSessionState: UiRequestState = UiRequestState.Idle,
    val sessionCreationRecovery: SessionCreationRecovery? = null,
    val questionState: UiRequestState = UiRequestState.Idle,
    val submitState: UiRequestState = UiRequestState.Idle,
) {
    val insufficientBalance: Boolean
        get() = (createSessionState as? UiRequestState.Error)?.exception == AppException.InsufficientBalance

    val showReplay: Boolean
        get() = phase == MockTestPhase.TRANSITION && question != null &&
            (question.part == 1 || question.part == 3) && !question.audioUrl.isNullOrBlank()

    val canReplay: Boolean
        get() = showReplay && (replay == QuestionReplay.AVAILABLE || replay == QuestionReplay.FAILED)
}
