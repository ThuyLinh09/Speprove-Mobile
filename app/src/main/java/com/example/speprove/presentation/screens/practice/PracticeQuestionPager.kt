package com.example.speprove.presentation.screens.practice

import android.util.Log
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.pagination.Pagination
import com.example.speprove.domain.models.question.PracticeQuestionGroup
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.params.question.GetQuestionsParams
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.presentation.common.UiRequestState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val QUESTION_PAGE_SIZE = 20

data class PracticeQuestionListState(
    val questions: List<Question> = emptyList(),
    val pagination: Pagination? = null,
    val requestState: UiRequestState = UiRequestState.Idle,
    val loadMoreState: UiRequestState = UiRequestState.Idle
)

internal class PracticeQuestionPager(
    private val scope: CoroutineScope,
    private val questionUseCase: QuestionUseCase,
    private val onReset: () -> Unit,
    private val onTargetFound: (Question, String) -> Unit,
    private val onTargetMissing: (String) -> Unit
) {
    private val _state = MutableStateFlow(PracticeQuestionListState())
    val state = _state.asStateFlow()
    private var request: QuestionListRequest? = null
    private var group: PracticeQuestionGroup? = null
    private var loadJob: Job? = null

    val forecastId: String? get() = request?.forecastId
    val part: Int? get() = request?.part

    fun load(forecastId: String, part: Int?, forecastTopicId: String?, category: String?, targetId: String?) {
        val next = QuestionListRequest(
            forecastId = forecastId,
            part = part,
            forecastTopicId = if (part == 1) forecastTopicId else null,
            category = if (part == 2) category else null,
            targetId = targetId
        )
        if (request == next && state.value.requestState != UiRequestState.Idle) return
        start(next)
    }

    fun retry() {
        val current = request ?: return
        if (loadJob?.isActive == true) return
        val error = state.value.requestState as? UiRequestState.Error
        if (current.targetId != null && group != null && error != null && error.exception != AppException.NotFound) {
            _state.update { it.copy(requestState = UiRequestState.Loading) }
            fetch(current)
        } else {
            start(current)
        }
    }

    fun loadMore() {
        val current = request ?: return
        val list = state.value
        if (list.requestState != UiRequestState.Success || list.pagination?.hasNext != true ||
            loadJob?.isActive == true
        ) return
        _state.update { it.copy(loadMoreState = UiRequestState.Loading) }
        fetch(current, appending = true)
    }

    private fun start(next: QuestionListRequest) {
        cancel()
        request = next
        group = null
        onReset()
        if (!next.isValid) {
            _state.value = PracticeQuestionListState(requestState = UiRequestState.Error(AppException.BadRequest))
            return
        }
        _state.value = PracticeQuestionListState(requestState = UiRequestState.Loading)
        fetch(next)
    }

    private fun fetch(current: QuestionListRequest, appending: Boolean = false) {
        val targetId = current.targetId.takeUnless { appending }
        var page = (state.value.pagination?.page ?: 0) + 1
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                val resolvedGroup = group ?: resolveGroup(current)
                ensureActive()
                group = resolvedGroup
                while (true) {
                    val result = questionUseCase.getQuestionPage(
                        GetQuestionsParams(
                            forecastId = current.forecastId,
                            part = resolvedGroup.part,
                            page = page,
                            limit = QUESTION_PAGE_SIZE,
                            topicId = resolvedGroup.topicId,
                            category = resolvedGroup.category
                        )
                    )
                    ensureActive()
                    val target = targetId?.let { id ->
                        result.items.firstOrNull { it.containsForecastQuestion(id) }
                    }
                    val needsMore = if (targetId == null) result.items.isEmpty() else target == null
                    val keepLoading = result.pagination.hasNext && needsMore
                    if (!keepLoading && targetId != null) {
                        onTargetFound(target ?: throw AppException.NotFound, targetId)
                    }
                    _state.update {
                        it.copy(
                            questions = (it.questions + result.items).distinctBy(Question::id),
                            pagination = result.pagination,
                            requestState = if (keepLoading) it.requestState else UiRequestState.Success,
                            loadMoreState = if (keepLoading) it.loadMoreState else UiRequestState.Idle
                        )
                    }
                    if (!keepLoading) break
                    page++
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = e as? AppException ?: AppException.Unknow
                if (error == AppException.NotFound && targetId != null) onTargetMissing(targetId)
                if (e !is AppException) Log.e("PracticeQuestionPager", "Failed to load page $page", e)
                _state.update {
                    if (appending) it.copy(loadMoreState = UiRequestState.Error(error))
                    else it.copy(requestState = UiRequestState.Error(error))
                }
            }
        }
        loadJob = job
        job.invokeOnCompletion {
            if (loadJob === job) {
                loadJob = null
                clearLoading()
            }
        }
        job.start()
    }

    private suspend fun resolveGroup(current: QuestionListRequest): PracticeQuestionGroup {
        current.targetId?.let { return questionUseCase.getPracticeQuestionGroup(it) }
        return PracticeQuestionGroup(
            part = current.part ?: throw AppException.BadRequest,
            topicId = current.forecastTopicId,
            category = current.category
        )
    }

    fun cancel() {
        val job = loadJob
        loadJob = null
        job?.cancel()
        clearLoading()
    }

    private fun clearLoading() {
        _state.update {
            when {
                it.requestState == UiRequestState.Loading -> it.copy(requestState = UiRequestState.Idle)
                it.loadMoreState == UiRequestState.Loading -> it.copy(loadMoreState = UiRequestState.Idle)
                else -> it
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
