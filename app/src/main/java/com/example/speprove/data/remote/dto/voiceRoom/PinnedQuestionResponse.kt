package com.example.speprove.data.remote.dto.voiceRoom

data class PinnedQuestionResponse(
    val questionId: String?,
    val content: String?,
    val part: Int?,
    val category: String? = null,
    val topicName: String? = null,
    val bulletPoints: List<String>? = null,
    val parentContent: String? = null,
    val pinnedBy: String? = null,
    val pinnedAt: String? = null
)
