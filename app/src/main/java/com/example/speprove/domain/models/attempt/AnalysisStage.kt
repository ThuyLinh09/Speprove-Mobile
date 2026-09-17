package com.example.speprove.domain.models.attempt

enum class AnalysisStage(
    val value: String
) {
    TRANSCRIBE("transcribe"),
    ASSESS("assess"),
    EVALUATE("evaluate"),
    SCORE_SESSION("score_session")
}