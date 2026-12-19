package com.example.speprove.domain.models.attempt

data class AttemptSummary(
    val overall: Double?,
    val fluency: Double?,
    val pronunciation: Double?,
    val lexical: Double?,
    val grammar: Double?,
    val transcriptPreview: String? = null,
    val estimated: Boolean = false
)