package com.example.speprove.presentation.screens.mockTest

import com.example.speprove.domain.models.speakingSession.MockTestQuestion
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import java.io.File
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
    DONE
}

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
    val remainingSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val notes: String = "",
    val isRecording: Boolean = false,
    val answerExpired: Boolean = false,
    val pendingAudio: File? = null,
    val uploadedAudioFileId: String? = null,
    val uploadedAudioIdSaved: Boolean = false,
    val recordingStatus: MockTestRecordingStatus = MockTestRecordingStatus.UNAVAILABLE,
    val errorMessage: String? = null,
    val submitError: String? = null,
    val insufficientBalance: Boolean = false,
    val sessionId: String? = null,
    val createSessionState: UiRequestState = UiRequestState.Idle,
    val sessionCreationRecovery: SessionCreationRecovery? = null,
    val questionState: UiRequestState = UiRequestState.Idle,
    val submitState: UiRequestState = UiRequestState.Idle,
) {
//    val question
//        get() = response?.question
}
