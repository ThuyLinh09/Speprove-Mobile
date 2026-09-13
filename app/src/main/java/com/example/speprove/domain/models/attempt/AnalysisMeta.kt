package com.example.speprove.domain.models.attempt

data class AnalysisMeta(
    val startedAt: String?,
    val finishedAt: String?,
    val currentStage: AnalysisStage?,
    val failedStage: AnalysisStage?,
    val error: String?,
    val warnings: List<String>?
)