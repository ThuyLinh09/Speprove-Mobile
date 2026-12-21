package com.example.speprove.domain.models.speakingSession

enum class SpeakingSessionType(
    val value: String,
    val creditCost: Int
) {
    MOCK_PART_1("mock_p1", 40),
    MOCK_PART_2("mock_p2", 20),
    MOCK_PART_3("mock_p3", 50),
    FULL_TEST("full_test", 100)
}
