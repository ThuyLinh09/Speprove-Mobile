package com.example.speprove.presentation.common.config

import com.example.speprove.R
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.models.MockTestModeInfo

val mockTestModeConfigs = listOf(
    MockTestModeInfo(
        type = SpeakingSessionType.FULL_TEST,
        partLabel = "Full Test",
        title = "Complete Speaking Test",
        descriptionRes = R.string.mock_selection_full_summary,
        durationMinutes = "11–14",
        questionCount = 14,
        credits = 100,
    ),
    MockTestModeInfo(
        type = SpeakingSessionType.MOCK_PART_1,
        partLabel = "Part 1",
        title = "Introduction & Interview",
        descriptionRes = R.string.mock_selection_part1_summary,
        durationMinutes = "4–5",
        questionCount = 9,
        credits = 40,
    ),
    MockTestModeInfo(
        type = SpeakingSessionType.MOCK_PART_2,
        partLabel = "Part 2",
        title = "Long Turn",
        descriptionRes = R.string.mock_selection_part2_summary,
        durationMinutes = "3–4",
        questionCount = 1,
        credits = 20,
    ),
    MockTestModeInfo(
        type = SpeakingSessionType.MOCK_PART_3,
        partLabel = "Part 3",
        title = "Discussion",
        descriptionRes = R.string.mock_selection_part3_summary,
        durationMinutes = "4–5",
        questionCount = 4,
        credits = 50,
    ),
)

fun getMockTestModeInfo(
    type: SpeakingSessionType
): MockTestModeInfo {
    return mockTestModeConfigs.first { it.type == type }
}
