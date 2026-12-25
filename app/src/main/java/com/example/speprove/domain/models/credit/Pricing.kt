package com.example.speprove.domain.models.credit

import com.example.speprove.domain.models.speakingSession.SpeakingSessionType

data class Pricing(
    val practice: Map<Int, Int>,
    val mock: Map<SpeakingSessionType, Int>
)
