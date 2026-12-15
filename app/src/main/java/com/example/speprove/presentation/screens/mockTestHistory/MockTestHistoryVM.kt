package com.example.speprove.presentation.screens.mockTestHistory

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.remote.socket.MockTestSocketClient
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.pagination.PageResult
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import com.example.speprove.presentation.screens.mockTest.MockTestAnswerCleanup
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@HiltViewModel
class MockTestHistoryVM @Inject constructor(
    private val mockTestUseCase: MockTestUseCase,
    private val socket: MockTestSocketClient,
    private val answerCleanup: MockTestAnswerCleanup,
    @ApplicationContext private val context: Context,
): ViewModel() {
    private val _uiState = MutableStateFlow(MockTestHistoryUiState())
    val uiState: StateFlow<MockTestHistoryUiState> = _uiState.asStateFlow()
    private var sessionToRefresh: String? = null
    private var sessionRefreshJob: Job? = null
    private val mockTestHistoryPager = PagedListStateHolder<SpeakingSession, Unit>(
        scope = viewModelScope,
        initialFilter = Unit,
        itemKey = { it.id },
        loadPage = { request ->
            val result = mockTestUseCase.getSpeakingSessions(request.page, request.limit)
            PageResult(result.items, result.pagination.page, result.pagination.total, result.pagination.hasNext)
        }
    )

    init {
        viewModelScope.launch {
            mockTestHistoryPager.state.collect { page ->
                _uiState.update {
                    it.copy(
                        mockTestHistory = page.items,
                        mockTestHistoryTotal = page.total,
                        mockTestHistoryHasNext = page.hasNext,
                        mockTestHistoryLoadingMore = page.isLoadingMore,
                        mockTestHistoryLoadMoreError = page.loadMoreError?.let { error ->
                            context.getString(ErrorMessageProvider.get(error))
                        },
                        mockTestHistoryState = when {
                            page.isLoading -> UiRequestState.Loading
                            page.error != null -> UiRequestState.Error(page.error)
                            page.hasLoaded -> UiRequestState.Success
                            else -> UiRequestState.Idle
                        }
                    )
                }
            }
        }
        loadMockTestHistory()
    }

    fun loadMockTestHistory() {
        if (_uiState.value.retryState == UiRequestState.Loading) return
        sessionRefreshJob?.cancel()
        _uiState.update { it.copy(sessionRefreshError = null) }
        mockTestHistoryPager.refreshLoadedPages()
    }

    fun onSessionOpened(sessionId: String) {
        sessionToRefresh = sessionId
    }

    fun refreshReturnedSession() {
        val id = sessionToRefresh ?: return
        sessionToRefresh = null
        sessionRefreshJob?.cancel()
        _uiState.update { it.copy(sessionRefreshError = null) }
        sessionRefreshJob = viewModelScope.launch {
            val page = mockTestHistoryPager.state.first { !it.isLoading }
            if (page.items.none { it.id == id }) return@launch
            refreshSession(id, showError = true)
        }
    }

    fun observeResults() = viewModelScope.launch {
        mockTestHistoryPager.state
            .map { page -> !page.isLoading && page.items.any { it.status == HistorySessionStatus.PROCESSING } }
            .distinctUntilChanged()
            .collectLatest { hasPending ->
                if (hasPending) watchPendingResults()
            }
    }

    private suspend fun watchPendingResults() = coroutineScope {
        val updates = socket.updates().produceIn(this)
        while (true) {
            val event = withTimeoutOrNull(60_000L) { updates.receiveCatching() }
            if (event?.isClosed == true) break
            val id = (event?.getOrNull() as? MockTestSocketClient.Update.Session)?.id
            for (session in mockTestHistoryPager.state.value.items) {
                if (session.status == HistorySessionStatus.PROCESSING && (id == null || session.id == id)) {
                    refreshSession(session.id, showError = false)
                }
            }
        }
    }

    private suspend fun refreshSession(id: String, showError: Boolean) {
        try {
            val session = mockTestUseCase.getSpeakingSession(id)
            currentCoroutineContext().ensureActive()
            if (session.id != id) throw AppException.InvalidServerResponse
            mockTestHistoryPager.updateItem(id) { session.copy(attempts = it.attempts) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            if (error !is AppException) Log.e("MockTestHistoryVM", "Failed to refresh speaking session", error)
            if (showError) {
                _uiState.update { it.copy(sessionRefreshError = error as? AppException ?: AppException.Unknow) }
            }
        }
    }

    fun cleanUpSubmittedRecordings() = viewModelScope.launch {
        answerCleanup.discardConfirmedAnswers()
    }

    fun loadMoreMockTestHistory() = mockTestHistoryPager.loadMore()

    fun retrySpeakingSession(sessionId: String) {
        val page = mockTestHistoryPager.state.value
        if (sessionId.isBlank() || page.isLoading || _uiState.value.retryState == UiRequestState.Loading) return
        val session = page.items.firstOrNull { it.id == sessionId } ?: return
        if (session.status != HistorySessionStatus.FAILED || session.refundedAt != null) return
        _uiState.update { it.copy(retryingSessionId = sessionId, retryState = UiRequestState.Loading) }
        viewModelScope.launch {
            try {
                mockTestUseCase.retrySpeakingSession(sessionId)
                ensureActive()
                mockTestHistoryPager.updateItem(sessionId) {
                    it.copy(status = HistorySessionStatus.PROCESSING, finishedAt = null, scoringQueuedAt = null)
                }
                _uiState.update { it.copy(retryingSessionId = null, retryState = UiRequestState.Idle) }
            } catch (error: CancellationException) {
                _uiState.update { it.copy(retryingSessionId = null, retryState = UiRequestState.Idle) }
                throw error
            } catch (error: Exception) {
                ensureActive()
                val appError = error as? AppException ?: AppException.Unknow
                if (error !is AppException) Log.e("MockTestHistoryVM", "Failed to retry speaking session", error)
                _uiState.update {
                    it.copy(
                        retryingSessionId = null,
                        retryState = UiRequestState.Error(appError)
                    )
                }
            }
        }
    }

    fun dismissRetryError() {
        _uiState.update {
            if (it.retryState is UiRequestState.Error) it.copy(retryState = UiRequestState.Idle) else it
        }
    }
}
