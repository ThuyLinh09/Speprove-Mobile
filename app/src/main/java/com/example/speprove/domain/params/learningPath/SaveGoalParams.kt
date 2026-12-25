package com.example.speprove.domain.params.learningPath

import com.example.speprove.domain.models.learningPath.Pace

data class SaveGoalParams(
    val targetBand: Double,
    val examDate: String?,
    val studyDays: List<Int>,
    val pace: Pace,
    val speakingBand: Double?
)
