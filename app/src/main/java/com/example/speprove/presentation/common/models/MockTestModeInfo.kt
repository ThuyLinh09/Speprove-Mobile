package com.example.speprove.presentation.common.models

import androidx.annotation.StringRes
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType

data class MockTestModeInfo(
    val type: SpeakingSessionType,
    val partLabel: String,
    val title: String,
    @StringRes val descriptionRes: Int,
    val durationMinutes: Int,
    val questionCount: Int,
    val credits: Int,
) {
    val duration: String get() = "~$durationMinutes min"
    val questionInfo: String get() = if (questionCount == 1) "1 Question" else "$questionCount Questions"
}
