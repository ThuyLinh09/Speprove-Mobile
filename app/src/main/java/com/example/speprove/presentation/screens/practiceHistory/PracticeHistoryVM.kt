package com.example.speprove.presentation.screens.practiceHistory

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.remote.socket.AttemptSocketClient
import com.example.speprove.data.remote.socket.AttemptSocketClient.Update
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.params.attempt.ShareAttemptParams
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.attempt.AttemptAudioController
import com.example.speprove.presentation.common.components.attempt.AttemptDetailController
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

data class ShareDialogState(
    val attemptId: String,
    val makePublic: Boolean,
    val request: UiRequestState = UiRequestState.Idle
)

@HiltViewModel
class PracticeHistoryVM @Inject constructor(
    private val attemptUseCase: AttemptUseCase,
    audioFactory: AttemptAudioController.Factory,
    private val socket: AttemptSocketClient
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
    private val _shareDialog = MutableStateFlow<ShareDialogState?>(null)
    val shareDialog = _shareDialog.asStateFlow()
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

    fun loadHistory(questionId: String) {
        if (questionId == history.value.filter) return
        _shareDialog.value = null
        detail.reset()
        audio.reset()
        historyPager.setFilter(questionId)
    }

    fun refreshHistory() {
        if (shareDialog.value != null) return
        val page = history.value
        if (page.filter.isNotBlank() && !page.isLoading) historyPager.refreshLoadedPages()
    }

    fun loadMoreHistory() = historyPager.loadMore()

    fun requestShare(id: String) {
        val page = history.value
        if (page.isLoading || shareDialog.value != null) return
        val attempt = page.items.firstOrNull { it.id == id && it.status == AttemptStatus.DONE } ?: return
        _shareDialog.value = ShareDialogState(id, makePublic = !attempt.isPublic)
    }

    fun dismissShare() {
        if (shareDialog.value?.request != UiRequestState.Loading) _shareDialog.value = null
    }

    fun confirmShare() {
        val dialog = shareDialog.value ?: return
        if (dialog.request == UiRequestState.Loading) return
        val loading = dialog.copy(request = UiRequestState.Loading)
        _shareDialog.value = loading
        viewModelScope.launch {
            try {
                val updated = attemptUseCase.shareAttempt(dialog.attemptId, ShareAttemptParams(dialog.makePublic))
                ensureActive()
                if (shareDialog.value !== loading) return@launch
                historyPager.updateItem(updated.id) {
                    it.copy(isPublic = updated.isPublic, updatedAt = updated.updatedAt)
                }
                _shareDialog.value = null
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (shareDialog.value !== loading) return@launch
                _shareDialog.value = dialog.copy(
                    request = UiRequestState.Error(error as? AppException ?: AppException.Unknow)
                )
            }
        }
    }

    suspend fun observePendingAttempts() {
        combine(history, detail.state) { page, detailState ->
            val pendingId = detailState.selectedAttempt?.takeIf { it.id == detailState.expandedId && it.isAwaitingGrade }?.id
            page.filter.takeIf {
                !page.isLoading && page.items.any { it.isAwaitingGrade || it.id == pendingId }
            }
        }.distinctUntilChanged().collectLatest { questionId ->
            if (questionId != null) watchPendingAttempts(questionId)
        }
    }

    private suspend fun watchPendingAttempts(questionId: String) = coroutineScope {
        val updates = socket.updates(questionId).produceIn(this)
        var connected = false
        while (true) {
            val timeout = if (connected) 15_000L else 2_500L
            val result = withTimeoutOrNull(timeout) { updates.receiveCatching() }
            if (result?.isClosed == true) break
            val event = result?.getOrNull()
            when (event) {
                Update.Disconnected -> {
                    connected = false
                    continue
                }
                Update.Connected -> connected = true
                is Update.Attempt -> {
                    refreshPendingAttempt(questionId, event.id, event)
                    continue
                }
                null -> Unit
            }
            val openId = detail.currentAttempt?.takeIf { it.isAwaitingGrade }?.id
            for (item in history.value.items) {
                if (item.isAwaitingGrade || item.id == openId) refreshPendingAttempt(questionId, item.id)
            }
        }
    }

    private suspend fun refreshPendingAttempt(questionId: String, id: String, event: Update.Attempt? = null) {
        detail.awaitLoad(id)
        val current = pendingAttempt(questionId, id) ?: return
        if (current.isAwaitingGrade && event?.status == AttemptStatus.SCORING.name && event.stages.isNotEmpty()) {
            val open = detail.currentAttempt?.takeIf { it.id == id && it.isAwaitingGrade }
            val updated = (open ?: current).copy(status = AttemptStatus.SCORING, stages = event.stages)
            if (open != null) detail.updateIfExpanded(updated)
            updateSummary(updated)
            return
        }
        if (current.isAwaitingGrade && current.status.name == event?.status) return
        try {
            val attempt = attemptUseCase.getAttemptDetail(id)
            currentCoroutineContext().ensureActive()
            if (attempt.id != id || attempt.questionId != questionId) return
            detail.awaitLoad(id)
            val latest = pendingAttempt(questionId, id) ?: return
            if (!latest.accepts(attempt)) return
            detail.updateIfExpanded(attempt)
            updateSummary(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Log.d("PracticeHistoryVM", "Pending attempt refresh failed", e)
        }
    }

    private fun pendingAttempt(questionId: String, id: String): Attempt? {
        val page = history.value
        if (page.filter != questionId || page.isLoading) return null
        val open = detail.currentAttempt
        return page.items.firstOrNull {
            it.id == id && (it.isAwaitingGrade || (open?.id == id && open.isAwaitingGrade))
        }
    }

    private fun Attempt.accepts(other: Attempt): Boolean =
        other.updatedAt >= updatedAt && (isAwaitingGrade || !other.isAwaitingGrade)

    fun expandItem(resultId: String) {
        audio.reset()
        detail.expandItem(resultId)
    }

    private fun updateSummary(attempt: Attempt) {
        historyPager.updateItem(attempt.id) { summary ->
            if (!summary.accepts(attempt)) summary else summary.copy(
                status = attempt.status,
                isPublic = attempt.isPublic,
                summary = attempt.summary,
                refundedAt = attempt.refundedAt,
                failureCode = attempt.failureCode,
                stages = attempt.stages,
                updatedAt = attempt.updatedAt
            )
        }
    }
}
