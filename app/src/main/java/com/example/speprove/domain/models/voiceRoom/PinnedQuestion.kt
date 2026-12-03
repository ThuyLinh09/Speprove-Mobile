package com.example.speprove.domain.models.voiceRoom

data class PinnedQuestion(
    val questionId: String,
    val content: String,
    val part: Int,
    val category: String? = null,
    val topicName: String? = null,
    val bulletPoints: List<String> = emptyList(),
    val parentContent: String? = null,
    val pinnedBy: String? = null,
    val pinnedAt: String? = null
)
