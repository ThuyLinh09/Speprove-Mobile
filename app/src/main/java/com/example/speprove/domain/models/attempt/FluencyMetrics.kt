package com.example.speprove.domain.models.attempt

data class FluencyMetrics(
    val duration: Double?,
    val speechDuration: Double?,
    val wordCount: Int?,
    val speechRate: Double?,
    val articulationRate: Double?,
    val pauseCount: Int?,
    val longPauseCount: Int?,
    val totalPauseDuration: Double?,
    val pauseRatio: Double?,
    val meanLengthOfRun: Double?,
    val pauses: List<FluencyPause>?
)

data class FluencyPause(
    val startTime: Double,
    val endTime: Double,
    val duration: Double,
    val afterWordIndex: Int
)