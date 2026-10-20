package com.example.speprove.presentation.common.models

import com.example.speprove.domain.models.speakingSession.SpeakingSessionType

data class MockTestModeInfo(
    val type: SpeakingSessionType,
    val partLabel: String,
    val title: String,
    val description: String,
    val duration: String,
    val questionInfo: String,
    val credits: String,
)