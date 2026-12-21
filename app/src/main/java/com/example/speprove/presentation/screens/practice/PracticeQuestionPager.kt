package com.example.speprove.presentation.screens.practice

import android.util.Log
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.pagination.Pagination
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.params.question.GetQuestionsParams
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.presentation.common.UiRequestState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val QUESTION_PAGE_SIZE = 20
private const val MAX_CUE_CARDS = 100

data class PracticeQuestionListState(
    val questions: List<Question> = emptyList(),
    val pagination: Pagination? = null,
    val requestState: UiRequestState = UiRequestState.Idle,
    val loadMoreState: UiRequestState = UiRequestState.Idle,
    val expandedCards: Map<String, UiRequestState> = emptyMap()
)

internal class PracticeQuestionPager(
    private val scope: CoroutineScope,
    private val questionUseCase: QuestionUseCase,
    private val onReset: () -> Unit,
    private val onResume: (String) -> Unit
) {
    private val _state = MutableStateFlow(PracticeQuestionListState())
    val state = _state.asStateFlow()
    private var request: QuestionListRequest? = null
    private var query: GetQuestionsParams? = null
    private var loadJob: Job? = null
    private val cardJobs = mutableMapOf<String, Job>()

    val forecastId: String? get() = request?.forecastId

    fun load(forecastId: String, part: Int?, forecastTopicId: String?, category: String?, targetId: String?) {
        val next = QuestionListRequest(forecastId, part, forecastTopicId, category, targetId)
        if (request == next) return
        loadJob?.cancel()
        cancelCardLoads()
        request = next
        query = null
        _state.value = PracticeQuestionListState()
        onReset()
        when {
            !next.isValid -> _state.value = PracticeQuestionListState(
                requestState = UiRequestState.Error(AppException.BadRequest)
            )
            !targetId.isNullOrBlank() -> onResume(targetId)
            else -> start(requireNotNull(part), forecastTopicId, category)
        }
    }

    fun ensureList(detail: PracticeQuestionDetail) {
        if (query != null || detail.question.part == 3) return
        val question = detail.question
        val limit = if (question.part == 2 && question.order > QUESTION_PAGE_SIZE) {
            MAX_CUE_CARDS
        } else QUESTION_PAGE_SIZE
        start(question.part, detail.topicId, question.category, limit)
    }

    private fun start(part: Int, topicId: String?, category: String?, limit: Int = QUESTION_PAGE_SIZE) {
        query = GetQuestionsParams(
            forecastId = requireNotNull(forecastId),
            part = part,
            page = 1,
            limit = limit,
            topicId = topicId.takeIf { part == 1 },
            category = category.takeIf { part == 2 }
        )
        fetch()
    }

    fun retry() {
        if (loadJob?.isActive != true) fetch()
    }

    fun setCardExpanded(card: Question, expanded: Boolean) {
        if (card.part != 2) return
        if (!expanded) {
            cardJobs.remove(card.id)?.cancel()
            _state.update { it.copy(expandedCards = it.expandedCards - card.id) }
            return
        }
        val forecast = forecastId ?: return
        if (cardJobs[card.id]?.isActive == true) return
        if (card.childPart3 != null) {
            setCardState(card.id, UiRequestState.Success)
            return
        }
        setCardState(card.id, UiRequestState.Loading)
        cardJobs[card.id] = scope.launch {
            try {
                loadFollowUps(forecast, card.questionId)
                ensureActive()
                setCardState(card.id, UiRequestState.Success)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                setCardState(card.id, UiRequestState.Error(e as? AppException ?: AppException.Unknow))
            }
        }
    }

    private fun setCardState(id: String, request: UiRequestState) {
        _state.update { it.copy(expandedCards = it.expandedCards + (id to request)) }
    }

    fun cachedFollowUps(parentId: String): List<Question>? =
        state.value.questions.firstOrNull { it.part == 2 && it.questionId == parentId }?.childPart3

    suspend fun loadFollowUps(forecast: String, parentId: String): List<Question> {
        if (forecast == forecastId) cachedFollowUps(parentId)?.let { return it }
        val children = questionUseCase.getFollowUps(forecast, parentId)
        currentCoroutineContext().ensureActive()
        _state.update { list ->
            val index = list.questions.indexOfFirst { it.questionId == parentId && it.part == 2 }
            if (index == -1 || forecast != forecastId) return@update list
            val questions = list.questions.toMutableList()
            questions[index] = questions[index].copy(childPart3 = children, part3Count = children.size)
            list.copy(questions = questions)
        }
        return children
    }

    fun loadMore() {
        val list = state.value
        if (list.requestState == UiRequestState.Success && list.pagination?.hasNext == true &&
            loadJob?.isActive != true
        ) fetch(appending = true)
    }

    private fun cancelCardLoads() {
        cardJobs.values.forEach { it.cancel() }
        cardJobs.clear()
    }

    private fun fetch(appending: Boolean = false) {
        val params = query ?: return
        if (!appending) cancelCardLoads()
        val page = if (appending) (state.value.pagination?.page ?: 0) + 1 else 1
        _state.update {
            if (appending) it.copy(loadMoreState = UiRequestState.Loading)
            else PracticeQuestionListState(requestState = UiRequestState.Loading)
        }
        loadJob = scope.launch {
            try {
                var nextPage = page
                var result = questionUseCase.getQuestionPage(params.copy(page = nextPage))
                while (result.items.isEmpty() && result.pagination.hasNext) {
                    ensureActive()
                    result = questionUseCase.getQuestionPage(params.copy(page = ++nextPage))
                }
                ensureActive()
                _state.update {
                    it.copy(
                        questions = (it.questions + result.items).distinctBy(Question::id),
                        pagination = result.pagination,
                        loadMoreState = UiRequestState.Idle,
                        requestState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = UiRequestState.Error(e as? AppException ?: AppException.Unknow)
                if (e !is AppException) Log.e("PracticeQuestionPager", "Failed to load page $page", e)
                _state.update {
                    if (appending) it.copy(loadMoreState = error) else it.copy(requestState = error)
                }
            }
        }
    }

    private data class QuestionListRequest(
        val forecastId: String,
        val part: Int?,
        val forecastTopicId: String?,
        val category: String?,
        val targetId: String?
    ) {
        val isValid: Boolean
            get() = forecastId.isNotBlank() && (!targetId.isNullOrBlank() || when (part) {
                1 -> !forecastTopicId.isNullOrBlank()
                2 -> !category.isNullOrBlank()
                else -> false
            })
    }
}
