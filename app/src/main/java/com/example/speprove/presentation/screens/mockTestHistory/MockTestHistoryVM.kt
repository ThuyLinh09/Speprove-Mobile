package com.example.speprove.presentation.screens.mockTestHistory

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.pagination.PageResult
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MockTestHistoryVM @Inject constructor(
    private val mockTestUseCase: MockTestUseCase,
    @ApplicationContext private val context: Context,
): ViewModel() {
    private val _uiState = MutableStateFlow(MockTestHistoryUiState())
    val uiState: StateFlow<MockTestHistoryUiState> = _uiState.asStateFlow()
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

    fun loadMoreMockTestHistory() = mockTestHistoryPager.loadMore()

    fun retrySpeakingSession(sessionId: String) {
        if (_uiState.value.retryingSessionId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(retryingSessionId = sessionId, retryError = null) }
            try {
                mockTestUseCase.retrySpeakingSession(sessionId)
                _uiState.update { it.copy(retryingSessionId = null) }
                loadMockTestHistory()
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        retryingSessionId = null,
                        retryError = mockTestHistoryErrorMessage(error)
                    )
                }
            }
        }
    }

    fun dismissRetryError() = _uiState.update { it.copy(retryError = null) }

    private fun mockTestHistoryErrorMessage(error: Exception): String =
        if (error is AppException) context.getString(ErrorMessageProvider.get(error))
        else context.getString(R.string.mock_test_history_error)
}
