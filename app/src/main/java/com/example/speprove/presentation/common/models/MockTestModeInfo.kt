package com.example.speprove.presentation.common.models

import androidx.annotation.StringRes
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType

data class MockTestModeInfo(
    val type: SpeakingSessionType,
    val partLabel: String,
    val title: String,
    @StringRes val descriptionRes: Int,
    val durationMinutes: String,
    val questionCount: Int,
    val credits: Int,
)
