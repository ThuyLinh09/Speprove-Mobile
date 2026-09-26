package com.example.speprove.domain.models.attempt

data class Attempt(
    val id: String,
    val audioUrl: String,
    val isPublic : Boolean,
    val analysisProfile: AnalysisProfile?,
    val transcriptPreview: String?,
    val scores: AttemptScores?,
    val analysisMeta: AnalysisMeta?,
    val createdAt: String,
    val updatedAt: String
)