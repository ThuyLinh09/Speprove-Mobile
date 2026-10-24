package com.example.speprove.presentation.common.config

import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.models.MockTestModeInfo

val mockTestModeConfigs = listOf(
    MockTestModeInfo(
        type = SpeakingSessionType.MOCK_PART_1,
        partLabel = "Part 1",
        title = "Introduction & Interview",
        description = "Short questions about familiar topics",
        duration = "~5 min",
        questionInfo = "9 Questions",
        credits = "40 credits",
    ),
    MockTestModeInfo(
        type = SpeakingSessionType.MOCK_PART_2,
        partLabel = "Part 2",
        title = "Long Turn",
        description = "Prepare and speak about a given topic",
        duration = "~4 min",
        questionInfo = "1 Question",
        credits = "20 credits",
    ),
    MockTestModeInfo(
        type = SpeakingSessionType.MOCK_PART_3,
        partLabel = "Part 3",
        title = "Discussion",
        description = "Explore opinions and discuss ideas in greater depth",
        duration = "~5 min",
        questionInfo = "4 Questions",
        credits = "50 credits",
    ),
    MockTestModeInfo(
        type = SpeakingSessionType.FULL_TEST,
        partLabel = "Full Test",
        title = "Complete Speaking Test",
        description = "Complete all three parts of the IELTS Speaking test",
        duration = "~14 min",
        questionInfo = "14 Questions",
        credits = "100 credits",
    )
)

fun getMockTestModeInfo(
    type: SpeakingSessionType
): MockTestModeInfo {
    return mockTestModeConfigs.first { it.type == type }
}