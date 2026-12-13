package com.example.speprove.presentation.screens.mockTestHistory

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MockTestHistoryVM @Inject constructor(
    private val mockTestUseCase: MockTestUseCase,
    private val answerCleanup: MockTestAnswerCleanup,
    @ApplicationContext private val context: Context,
): ViewModel() {
    private val _uiState = MutableStateFlow(MockTestHistoryUiState())
    val uiState: StateFlow<MockTestHistoryUiState> = _uiState.asStateFlow()
    private var retryJob: Job? = null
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
        mockTestHistoryPager.refresh()
    }

    fun cleanUpSubmittedRecordings() = viewModelScope.launch {
        answerCleanup.discardConfirmedAnswers()
    }

    fun loadMoreMockTestHistory() = mockTestHistoryPager.loadMore()

    fun retrySpeakingSession(sessionId: String) {
        if (sessionId.isBlank() || retryJob?.isActive == true ||
            _uiState.value.retryState == UiRequestState.Loading
        ) return
        _uiState.update { it.copy(retryingSessionId = sessionId, retryState = UiRequestState.Loading) }
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                mockTestUseCase.retrySpeakingSession(sessionId)
                ensureActive()
                _uiState.update { it.copy(retryingSessionId = null, retryState = UiRequestState.Success) }
                loadMockTestHistory()
            } catch (error: CancellationException) {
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
        retryJob = job
        job.invokeOnCompletion {
            if (retryJob === job) {
                retryJob = null
                _uiState.update {
                    it.copy(
                        retryingSessionId = null,
                        retryState = if (it.retryState == UiRequestState.Loading) UiRequestState.Idle else it.retryState
                    )
                }
            }
        }
        job.start()
    }

    fun dismissRetryError() {
        _uiState.update {
            if (it.retryState is UiRequestState.Error) it.copy(retryState = UiRequestState.Idle) else it
        }
    }
}
