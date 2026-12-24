package com.example.speprove.presentation.screens.voiceRoomDetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Part2Category
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.voiceRoom.PinnedQuestion
import com.example.speprove.domain.params.question.GetQuestionsParams
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class VoiceRoomQuestionsVM @Inject constructor(
    private val forecastUseCase: ForecastUseCase,
    private val questionUseCase: QuestionUseCase
) : ViewModel() {
    private val selection = MutableStateFlow(VoiceRoomQuestionSelection())
    private val forecastState = MutableStateFlow<UiRequestState>(UiRequestState.Idle)
    private val topics = PagedListStateHolder<ForecastTopic, String>(
        scope = viewModelScope, initialFilter = "", itemKey = { it.id }, pageSize = 12,
        loadPage = { request ->
            forecastUseCase.getListForecastTopic(request.filter, request.page, request.limit, request.search)
        }
    )
    private val questions = PagedListStateHolder<Question, VoiceRoomQuestionSelection>(
        scope = viewModelScope, initialFilter = VoiceRoomQuestionSelection(), itemKey = { it.id }, pageSize = 12,
        loadPage = { request ->
            val filter = request.filter
            questionUseCase.getQuestionPage(
                GetQuestionsParams(
                    forecastId = requireNotNull(filter.forecast).id,
                    part = filter.part,
                    page = request.page,
                    limit = request.limit,
                    topicId = filter.topic?.id,
                    category = filter.category?.value,
                    search = request.search
                )
            )
        }
    )
    val uiState = combine(selection, forecastState, topics.state, questions.state) { selected, request, t, q ->
        VoiceRoomQuestionsUiState(selected, request,
            if (t.filter == selected.forecast?.id) t else PagedListState(filter = selected.forecast?.id.orEmpty(), isLoading = true),
            if (q.filter == selected) q else PagedListState(filter = selected, isLoading = true))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoiceRoomQuestionsUiState())

    fun load() {
        if (selection.value.forecast != null || forecastState.value == UiRequestState.Loading) return
        forecastState.value = UiRequestState.Loading
        viewModelScope.launch {
            try {
                val forecast = currentForecast()
                if (forecast != null) {
                    selection.value = VoiceRoomQuestionSelection(forecast = forecast)
                    topics.setFilter(forecast.id)
                }
                forecastState.value = UiRequestState.Success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                forecastState.value = UiRequestState.Error(e as? AppException ?: AppException.Unknow)
            }
        }
    }

    private suspend fun currentForecast(): Forecast? {
        selection.value.forecast?.let { return it }
        val items = forecastUseCase.getListForecast(page = 1, limit = 10, search = "").items
        return items.firstOrNull { it.isActive } ?: items.firstOrNull()
    }

    suspend fun loadPinnedQuestions(pinned: PinnedQuestion): List<Question> {
        val forecastId = currentForecast()?.id ?: return emptyList()
        return when (pinned.part) {
            1 -> loadPinnedTopic(forecastId, pinned)
            2 -> questionUseCase.getFollowUps(forecastId, pinned.questionId)
            3 -> loadPinnedCard(forecastId, pinned)
            else -> emptyList()
        }
    }

    private suspend fun loadPinnedTopic(forecastId: String, pinned: PinnedQuestion): List<Question> {
        val name = pinned.topicName?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyList()
        val topics = forecastUseCase.getListForecastTopic(forecastId, page = 1, limit = 100, search = name)
        for (topic in topics.items) {
            if (!topic.topic.name.trim().equals(name, ignoreCase = true)) continue
            val group = questionUseCase.getQuestionPage(
                GetQuestionsParams(forecastId, part = 1, page = 1, limit = 20, topicId = topic.id)
            ).items
            if (group.any { it.questionId == pinned.questionId }) return group
        }
        return emptyList()
    }

    private suspend fun loadPinnedCard(forecastId: String, pinned: PinnedQuestion): List<Question> {
        val parent = pinned.parentContent?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyList()
        val cards = questionUseCase.getQuestionPage(
            GetQuestionsParams(forecastId, part = 2, page = 1, limit = 100, search = parent)
        )
        for (card in cards.items) {
            if (!card.content.trim().equals(parent, ignoreCase = true)) continue
            val children = questionUseCase.getFollowUps(forecastId, card.questionId)
            if (children.any { it.questionId == pinned.questionId }) return listOf(card) + children
        }
        return emptyList()
    }

    suspend fun loadFollowUps(card: Question): Question {
        val forecast = selection.value.forecast ?: throw AppException.NotFound
        val loaded = questionUseCase.loadFollowUps(forecast.id, card)
        questions.updateItem(card.id) { loaded }
        return loaded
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
        val current = questions.state.value
        if (current.filter != selection.value) questions.setFilter(selection.value, search = "")
        else if (!current.hasLoaded && !current.isLoading) questions.refresh()
    }

    fun back() {
        selection.update { it.copy(topic = null, category = null) }
    }

    fun search(value: String) {
        when {
            selection.value.showingQuestions -> questions.search(value)
            selection.value.part == 1 -> topics.search(value)
        }
    }

    fun refresh() {
        when {
            selection.value.showingQuestions -> questions.refresh()
            selection.value.forecast == null -> load()
            selection.value.part == 1 -> topics.refresh()
        }
    }

    fun loadMore() {
        when {
            selection.value.showingQuestions -> questions.loadMore()
            selection.value.part == 1 -> topics.loadMore()
        }
    }
}
