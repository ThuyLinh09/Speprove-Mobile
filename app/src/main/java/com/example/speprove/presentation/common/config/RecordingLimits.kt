package com.example.speprove.presentation.common.config

internal const val MIN_RECORDING_SECONDS = 10

internal fun speakingTimeSeconds(part: Int): Int = when (part) {
    1 -> 30
    2 -> 120
    else -> 45
}
