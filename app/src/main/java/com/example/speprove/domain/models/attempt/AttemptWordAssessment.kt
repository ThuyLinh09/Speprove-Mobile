package com.example.speprove.domain.models.attempt

data class AttemptWordAssessment(
    val wordIndex: Int,
    val word: String,
    val accuracyScore: Double?,
    val errorType: String?,
    val startTime: Double?,
    val endTime: Double?,
    val punctuationAfter: String?,
    val expectedIpa: String?,
    val spokenIpa: String?,
    val phonemes: List<AttemptPhonemeAssessment>?
)

data class AttemptPhonemeAssessment(
    val phoneme: String?,
    val expectedIpa: String?,
    val spokenIpa: String?,
    val accuracyScore: Double?
)