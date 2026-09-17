package com.example.speprove.domain.api.attempt

import com.example.speprove.domain.models.attempt.AnalysisMeta
import com.example.speprove.domain.models.attempt.AnalysisProfile
import com.example.speprove.domain.models.attempt.AttemptScores

data class AttemptResponse(
    val id: String,
    val speakingSessionId: String?,
    val mode: String,
    val forecastQuestionId: String,
    val audioUrl: String,
    val duration: Int?,
    val part: Int,
    val order: Int,
    val status: Int,
    val isPublic : Boolean,
    val analysisProfile: AnalysisProfile?,
    val analysisVersion: String?,
    val transcriptPreview: String?,
    val scores: AttemptScores?,
    val analysisMeta: AnalysisMeta?,
    val createdAt: String,
    val updatedAt: String
)