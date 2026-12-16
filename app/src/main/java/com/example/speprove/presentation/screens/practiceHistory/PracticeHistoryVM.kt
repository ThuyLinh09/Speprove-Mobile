package com.example.speprove.presentation.screens.practiceHistory

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.attempt.AttemptAudioController
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PracticeHistoryVM @Inject constructor(
    private val attemptUseCase: AttemptUseCase,
    audioFactory: AttemptAudioController.Factory
) : ViewModel() {
    private val _uiState = MutableStateFlow(PracticeHistoryUiState())
    val uiState: StateFlow<PracticeHistoryUiState> = _uiState.asStateFlow()
    private val historyPager = PagedListStateHolder<Attempt, String>(
        scope = viewModelScope,
        initialFilter = "",
        itemKey = Attempt::id,
        pageSize = 12,
        loadPage = { request ->
            attemptUseCase.getListAttempt(request.filter, request.page, request.limit)
        }
    )
    val history = historyPager.state
    private var detailJob: Job? = null

    val audio = audioFactory.create(viewModelScope) {
        val state = _uiState.value
        state.selectedAttempt?.takeIf { it.id == state.expandedId }
    }

    init {
        addCloseable(audio)
        viewModelScope.launch {
            history.collect { page ->
                if (page.isLoading || page.error != null) return@collect
                val state = _uiState.value
                val detail = state.selectedAttempt?.takeIf { it.id == state.expandedId } ?: return@collect
                val summary = page.items.firstOrNull { it.id == detail.id } ?: return@collect
                if (detail.isAwaitingGrade && !summary.isAwaitingGrade && detailJob?.isActive != true) {
                    loadAttemptDetail(detail.id, quietly = true)
                }
            }
        }
    }

    fun loadHistory(forecastQuestionId: String) {
        if (forecastQuestionId == history.value.filter) return
        detailJob?.cancel()
        audio.reset()
        _uiState.update {
            it.copy(selectedAttempt = null, expandedId = null, attemptDetailState = UiRequestState.Idle)
        }
        historyPager.setFilter(forecastQuestionId)
    }

    fun refreshHistory() {
        val page = history.value
        if (page.filter.isNotBlank() && !page.isLoading) historyPager.refreshLoadedPages()
    }

    fun loadMoreHistory() = historyPager.loadMore()

    suspend fun pollPendingAttempts() {
        while (true) {
            delay(5_000)
            val page = history.value
            if (page.isLoading || page.isLoadingMore) continue
            val openPendingId = expandedPendingAttemptId()
            for (pending in page.items.filter { it.isAwaitingGrade || it.id == openPendingId }) {
                if (!canPollAttempt(page.filter, pending.id)) continue
                try {
                    val attempt = attemptUseCase.getAttemptDetail(pending.id)
                    currentCoroutineContext().ensureActive()
                    val gradeChanged = !attempt.isAwaitingGrade ||
                        (pending.isAwaitingGrade && attempt.status != pending.status)
                    if (gradeChanged && canPollAttempt(page.filter, pending.id)) {
                        applyAttemptDetail(attempt)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    currentCoroutineContext().ensureActive()
                    Log.d("PracticeHistoryVM", "Pending attempt refresh failed", e)
                }
            }
        }
    }

    private fun canPollAttempt(forecastQuestionId: String, id: String): Boolean {
        val page = history.value
        val openPendingId = expandedPendingAttemptId()
        return page.filter == forecastQuestionId && !page.isLoading && !page.isLoadingMore &&
            page.items.any { it.id == id && (it.isAwaitingGrade || it.id == openPendingId) } &&
            !(_uiState.value.expandedId == id && detailJob?.isActive == true)
    }

    private fun expandedPendingAttemptId(): String? {
        val state = _uiState.value
        return state.selectedAttempt?.takeIf { it.id == state.expandedId && it.isAwaitingGrade }?.id
    }

    fun expandItem(resultId: String) {
        detailJob?.cancel()
        audio.reset()
        val isCollapsing = _uiState.value.expandedId == resultId
        _uiState.update { state ->
            state.copy(
                expandedId = if (isCollapsing) null else resultId,
                attemptDetailState = if (isCollapsing) UiRequestState.Idle else state.attemptDetailState
            )
        }
        if (!isCollapsing) getAttemptDetail(resultId)
    }

    fun getAttemptDetail(id: String) = loadAttemptDetail(id, quietly = false)

    private fun loadAttemptDetail(id: String, quietly: Boolean) {
        if (_uiState.value.expandedId != id) return
        val cached = _uiState.value.selectedAttempt
        if (!quietly && cached?.id == id && !cached.isAwaitingGrade) {
            _uiState.update { it.copy(attemptDetailState = UiRequestState.Success) }
            return
        }
        detailJob?.cancel()
        if (!quietly) audio.reset()
        detailJob = viewModelScope.launch {
            if (!quietly) {
                _uiState.update { it.copy(selectedAttempt = null, attemptDetailState = UiRequestState.Loading) }
            }

            try {
                val attempt = attemptUseCase.getAttemptDetail(id)
                ensureActive()
                applyAttemptDetail(attempt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                if (!quietly) {
                    _uiState.update {
                        it.copy(attemptDetailState = UiRequestState.Error(e as? AppException ?: AppException.Unknow))
                    }
                }
            }
        }
    }

    private fun applyAttemptDetail(attempt: Attempt) {
        _uiState.update { state ->
            if (state.expandedId == attempt.id) {
                state.copy(selectedAttempt = attempt, attemptDetailState = UiRequestState.Success)
            } else state
        }
        historyPager.updateItem(attempt.id) { summary ->
            if (summary.updatedAt > attempt.updatedAt) summary else summary.copy(
                status = attempt.status,
                scores = attempt.scores,
                transcriptPreview = attempt.transcriptPreview,
                updatedAt = attempt.updatedAt
            )
        }
    }
}

private val Attempt.isAwaitingGrade: Boolean get() = status == 0 || status == 1
