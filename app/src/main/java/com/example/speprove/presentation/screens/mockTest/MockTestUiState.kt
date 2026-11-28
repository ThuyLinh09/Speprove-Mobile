package com.example.speprove.presentation.screens.mockTest

import com.example.speprove.data.remote.dto.mockTest.MockTestQuestionResponse
import com.example.speprove.data.remote.dto.mockTest.SpeakingSessionQuestionResponse
import java.io.File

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

data class MockTestUiState(
    val phase: MockTestPhase = MockTestPhase.LOBBY,
    val response: SpeakingSessionQuestionResponse? = null,
    val question: MockTestQuestionResponse? = null,
    val remainingSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val notes: String = "",
    val isRecording: Boolean = false,
    val failedAudio: File? = null,
    val errorMessage: String? = null,
    val submitError: String? = null,
    val insufficientBalance: Boolean = false,
    val sessionId: String? = null,
) {
//    val question
//        get() = response?.question
}
