package com.example.speprove.presentation.screens.voiceRoomDetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Part2Category
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.common.pagination.PageResult
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class VoiceRoomQuestionsVM @Inject constructor(
    forecastUseCase: ForecastUseCase,
    questionUseCase: QuestionUseCase
) : ViewModel() {
    private val selection = MutableStateFlow(VoiceRoomQuestionSelection())
    private val forecasts = PagedListStateHolder<Forecast, Unit>(
        scope = viewModelScope, initialFilter = Unit, itemKey = { it.id }, pageSize = 12,
        loadPage = { request ->
            val page = forecastUseCase.getListForecast(request.page, request.limit, request.search)
            PageResult(page.items, page.pagination.page, page.pagination.total, page.pagination.hasNext)
        }
    )
    private val topics = PagedListStateHolder<ForecastTopic, String>(
        scope = viewModelScope, initialFilter = "", itemKey = { it.id }, pageSize = 12,
        loadPage = { request ->
            val page = forecastUseCase.getListForecastTopic(request.filter, request.page, request.limit, request.search)
            PageResult(page.items, page.pagination.page, page.pagination.total, page.pagination.hasNext)
        }
    )
    private val questions = PagedListStateHolder<Question, VoiceRoomQuestionSelection>(
        scope = viewModelScope, initialFilter = VoiceRoomQuestionSelection(), itemKey = { it.id }, pageSize = 12,
        loadPage = { request ->
            val filter = request.filter
            val page = questionUseCase.getQuestionPage(
                requireNotNull(filter.forecast).id, filter.part, filter.topic?.id, filter.category?.value,
                request.page, request.limit, request.search
            )
            PageResult(page.items, page.pagination.page, page.pagination.total, page.pagination.hasNext)
        }
    )
    val uiState = combine(selection, forecasts.state, topics.state, questions.state) { selected, f, t, q ->
        VoiceRoomQuestionsUiState(selected, f,
            if (t.filter == selected.forecast?.id) t else PagedListState(filter = selected.forecast?.id.orEmpty(), isLoading = true),
            if (q.filter == selected) q else PagedListState(filter = selected, isLoading = true))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoiceRoomQuestionsUiState())

    fun load() {
        if (!forecasts.state.value.hasLoaded && !forecasts.state.value.isLoading) forecasts.refresh()
    }

    fun selectForecast(forecast: Forecast) {
        selection.value = VoiceRoomQuestionSelection(forecast = forecast)
        if (topics.state.value.filter != forecast.id) topics.setFilter(forecast.id)
        else if (!topics.state.value.hasLoaded) topics.refresh()
    }

    fun selectPart(part: Int) {
        selection.update { it.copy(part = part, topic = null, category = null) }
    }

    fun selectTopic(topic: ForecastTopic) {
        selection.update { it.copy(topic = topic, category = null) }
        loadQuestions()
    }

    fun selectCategory(category: Part2Category) {
        selection.update { it.copy(category = category, topic = null) }
        loadQuestions()
    }

    private fun loadQuestions() {
        if (questions.state.value.filter != selection.value) questions.setFilter(selection.value)
        else if (!questions.state.value.hasLoaded) questions.refresh()
    }

    fun back(): Boolean {
        val selected = selection.value
        return when {
            selected.showingQuestions -> { selection.value = selected.copy(topic = null, category = null); true }
            selected.forecast != null -> { selection.value = VoiceRoomQuestionSelection(); true }
            else -> false
        }
    }

    fun search(value: String) {
        when {
            selection.value.showingQuestions -> questions.search(value)
            selection.value.forecast == null -> forecasts.search(value)
            selection.value.part == 1 -> topics.search(value)
        }
    }

    fun refresh() {
        when {
            selection.value.showingQuestions -> questions.refresh()
            selection.value.forecast == null -> forecasts.refresh()
            selection.value.part == 1 -> topics.refresh()
        }
    }

    fun loadMore() {
        when {
            selection.value.showingQuestions -> questions.loadMore()
            selection.value.forecast == null -> forecasts.loadMore()
            selection.value.part == 1 -> topics.loadMore()
        }
    }
}
