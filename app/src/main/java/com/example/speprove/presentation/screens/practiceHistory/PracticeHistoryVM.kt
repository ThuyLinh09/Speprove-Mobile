package com.example.speprove.presentation.screens.practiceHistory

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.presentation.common.components.attempt.AttemptAudioController
import com.example.speprove.presentation.common.components.attempt.AttemptDetailController
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PracticeHistoryVM @Inject constructor(
    private val attemptUseCase: AttemptUseCase,
    audioFactory: AttemptAudioController.Factory
) : ViewModel() {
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
    val detail = AttemptDetailController(
        scope = viewModelScope,
        attemptUseCase = attemptUseCase,
        canReuse = { !it.isAwaitingGrade },
        onLoaded = ::updateSummary
    )
    val audio = audioFactory.create(viewModelScope) { detail.currentAttempt }

    init {
        addCloseable(audio)
        viewModelScope.launch {
            history.collect { page ->
                if (page.isLoading || page.error != null) return@collect
                val attempt = detail.currentAttempt ?: return@collect
                if (!attempt.isAwaitingGrade) return@collect
                val summary = page.items.firstOrNull { it.id == attempt.id } ?: return@collect
                if (!summary.isAwaitingGrade) {
                    detail.refreshQuietly(attempt.id)
                }
            }
        }
    }

    fun loadHistory(forecastQuestionId: String) {
        if (forecastQuestionId == history.value.filter) return
        detail.reset()
        audio.reset()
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
                        detail.updateIfExpanded(attempt)
                        updateSummary(attempt)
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
            !detail.isLoading(id)
    }

    private fun expandedPendingAttemptId(): String? =
        detail.currentAttempt?.takeIf { it.isAwaitingGrade }?.id

    fun expandItem(resultId: String) {
        audio.reset()
        detail.expandItem(resultId)
    }

    private fun updateSummary(attempt: Attempt) {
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
