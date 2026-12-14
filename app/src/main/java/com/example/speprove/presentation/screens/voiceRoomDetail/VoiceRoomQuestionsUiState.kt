package com.example.speprove.presentation.screens.voiceRoomDetail

import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Part2Category
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.pagination.PagedListState

// The browser stays inside the room route, so browsing never interrupts audio or chat.
data class VoiceRoomQuestionSelection(
    val forecast: Forecast? = null,
    val part: Int = 1,
    val topic: ForecastTopic? = null,
    val category: Part2Category? = null
) {
    val showingQuestions: Boolean get() = forecast != null && (topic != null || category != null)
}

data class VoiceRoomQuestionsUiState(
    val selection: VoiceRoomQuestionSelection = VoiceRoomQuestionSelection(),
    val forecastState: UiRequestState = UiRequestState.Idle,
    val topics: PagedListState<ForecastTopic, String> = PagedListState(filter = ""),
    val questions: PagedListState<Question, VoiceRoomQuestionSelection> = PagedListState(filter = VoiceRoomQuestionSelection())
)
