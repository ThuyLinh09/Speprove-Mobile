package com.example.speprove.domain.models.speakingSession

enum class SpeakingSessionType(
    val value: String,
    val pricingPart: Int?
) {
    MOCK_PART_1("mock_p1", 1),
    MOCK_PART_2("mock_p2", 2),
    MOCK_PART_3("mock_p3", 3),
    FULL_TEST("full_test", null),

    // Free tests of the learning path
    PLACEMENT("placement", null),
    MILESTONE("milestone", null);

    val isLevelTest: Boolean get() = this == PLACEMENT || this == MILESTONE
}
