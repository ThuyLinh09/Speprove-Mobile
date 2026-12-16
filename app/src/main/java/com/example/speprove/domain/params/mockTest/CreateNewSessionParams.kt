package com.example.speprove.domain.params.mockTest

import com.example.speprove.domain.models.speakingSession.SpeakingSessionType

data class CreateNewSessionParams(
    val voiceId: String? = null,
    val type: SpeakingSessionType
)
