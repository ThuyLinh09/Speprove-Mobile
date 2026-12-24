package com.example.speprove.domain.models.speakingSession

data class SpeakingSessionResult(
    val fluency: Double?,
    val lexical: Double?,
    val grammar: Double?,
    val pronunciation: Double?,
    val overall: Double?,
    val estimated: Boolean = false,
    val byPart: List<PartResult>? = null,
    /** Before rounding to half a band */
    val average: Double? = null
) {
    data class PartResult(val part: Int, val overall: Double?)
}
