package com.example.speprove.domain.params.attempt

data class CreateAttemptParams(
    val mockTestId: String? = null,
    val questionId: String,
    val audioFileId: String
)
