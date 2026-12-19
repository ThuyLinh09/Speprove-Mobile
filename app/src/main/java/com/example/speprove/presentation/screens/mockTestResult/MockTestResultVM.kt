package com.example.speprove.presentation.screens.mockTestResult

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.local.ViewedMockTestResults
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.attempt.AttemptAudioController
import com.example.speprove.presentation.common.components.attempt.AttemptDetailController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import javax.inject.Inject

@HiltViewModel
class MockTestResultVM @Inject constructor(
    private val mockTestUseCase: MockTestUseCase,
    attemptUseCase: AttemptUseCase,
    private val viewedResults: ViewedMockTestResults,
    audioFactory: AttemptAudioController.Factory
) : ViewModel() {
    private val _uiState = MutableStateFlow(MockTestResultUiState())
    val uiState = _uiState.asStateFlow()
    private var requestedSessionId: String? = null
    private var loadJob: Job? = null

    val detail = AttemptDetailController(viewModelScope, attemptUseCase)
    val audio = audioFactory.create(viewModelScope) { detail.currentAttempt }

    init {
        addCloseable(audio)
    }

    fun load(sessionId: String, refresh: Boolean = false) {
        if (requestedSessionId == sessionId && (!refresh || loadJob?.isActive == true)) return
        requestedSessionId = sessionId
        loadJob?.cancel()
        detail.reset()
        audio.reset()
        loadJob = viewModelScope.launch {
            _uiState.value = MockTestResultUiState(resultState = UiRequestState.Loading)
            try {
                if (sessionId.isBlank()) throw AppException.InvalidServerResponse
                val session = mockTestUseCase.getSpeakingSession(sessionId)
                ensureActive()
                if (session.id != sessionId) throw AppException.InvalidServerResponse
                _uiState.update {
                    it.copy(
                        resultState = UiRequestState.Success,
                        session = session
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                _uiState.update {
                    it.copy(resultState = UiRequestState.Error(error as? AppException ?: AppException.Unknow))
                }
            }
        }
    }

    suspend fun observePendingResult(sessionId: String) {
        while (true) {
            val current = _uiState.value
            val session = current.session ?: return
            if (session.id != sessionId ||
                (session.status != SpeakingSessionStatus.PROCESSING && session.status != SpeakingSessionStatus.IN_PROGRESS)
            ) return
            delay(3_000)
            if (_uiState.value !== current) continue
            try {
                val updated = mockTestUseCase.getSpeakingSession(sessionId)
                currentCoroutineContext().ensureActive()
                if (updated.id != sessionId) throw AppException.InvalidServerResponse
                _uiState.compareAndSet(current, current.copy(session = updated))
            } catch (error: CancellationException) {
                throw error
            } catch (error: AppException.TooManyRequests) {
                delay((error.retryAfterSeconds ?: 30) * 1_000L)
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                _uiState.compareAndSet(current, current.copy(
                    resultState = UiRequestState.Error(error as? AppException ?: AppException.Unknow)
                ))
                return
            }
        }
    }

    fun markViewed(sessionId: String) {
        val state = _uiState.value
        if (state.session?.id == sessionId && state.gradedResult != null) {
            viewedResults.markViewed(sessionId)
        }
    }

    fun expandItem(resultId: String) {
        audio.reset()
        detail.expandItem(resultId)
    }
}
