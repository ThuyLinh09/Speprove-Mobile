package com.example.speprove.presentation.screens.mockTestHistory

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.remote.socket.MockTestSocketClient
import com.example.speprove.data.remote.socket.MockTestSocketClient.Update
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import com.example.speprove.presentation.screens.mockTest.MockTestAnswerCleanup
import dagger.hilt.android.lifecycle.HiltViewModel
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
) : ViewModel() {
    private val _uiState = MutableStateFlow(MockTestHistoryUiState())
    val uiState: StateFlow<MockTestHistoryUiState> = _uiState.asStateFlow()
    private var sessionToRefresh: String? = null
    private var sessionRefreshJob: Job? = null
    private val mockTestHistoryPager = PagedListStateHolder<SpeakingSession, Unit>(
        scope = viewModelScope,
        initialFilter = Unit,
        itemKey = { it.id },
        loadPage = { request ->
            mockTestUseCase.getSpeakingSessions(request.page, request.limit)
        }
    )

    init {
        viewModelScope.launch {
            mockTestHistoryPager.state.collect { page ->
                _uiState.update { it.copy(history = page) }
            }
        }
        loadMockTestHistory()
    }

    fun loadMockTestHistory() {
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
            .map { page -> !page.isLoading && page.items.any { it.canChange() } }
            .distinctUntilChanged()
            .collectLatest { hasPending ->
                if (hasPending) watchPendingResults()
            }
    }

    private fun SpeakingSession.canChange() = when (status) {
        SpeakingSessionStatus.NOT_STARTED, SpeakingSessionStatus.IN_PROGRESS, SpeakingSessionStatus.PROCESSING -> true
        SpeakingSessionStatus.FAILED -> refundedAt == null
        else -> false
    }

    private suspend fun watchPendingResults() = coroutineScope {
        val updates = socket.updates().produceIn(this)
        var connected = false
        while (true) {
            val wait = if (connected) 30_000L else 5_000L
            val result = withTimeoutOrNull(wait) { updates.receiveCatching() }
            if (result?.isClosed == true) break
            val event = result?.getOrNull()
            when (event) {
                Update.Disconnected -> {
                    connected = false
                    continue
                }
                Update.Connected -> connected = true
                is Update.Session -> {
                    if (mockTestHistoryPager.state.value.items.any { it.id == event.id && it.canChange() }) {
                        refreshSession(event.id, showError = false)
                    }
                    continue
                }
                null -> Unit
            }
            for (session in mockTestHistoryPager.state.value.items) {
                if (session.status == SpeakingSessionStatus.PROCESSING) {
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
            mockTestHistoryPager.updateItem(id) { previous ->
                if (previous.refundedAt != null || (previous.hasFinishedAnswering && !session.hasFinishedAnswering) ||
                    (previous.status == SpeakingSessionStatus.COMPLETED && session.status != previous.status) ||
                    (previous.status == SpeakingSessionStatus.FAILED && session.status != previous.status)
                ) previous else session.copy(attempts = previous.attempts)
            }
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
}
