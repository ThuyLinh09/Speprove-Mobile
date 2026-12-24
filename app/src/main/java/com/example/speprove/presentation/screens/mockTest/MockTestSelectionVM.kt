package com.example.speprove.presentation.screens.mockTest

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.local.ViewedMockTestResults
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.domain.useCases.CreditUseCase
import com.example.speprove.presentation.common.PricingStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

internal enum class SessionAction { Resume, Processing, Result }

internal data class RecentMockTest(
    val id: String,
    val mode: SpeakingSessionType,
    val action: SessionAction,
    val band: Double? = null
)

@HiltViewModel
class MockTestSelectionVM @Inject constructor(
    private val mockTests: MockTestUseCase,
    private val viewedResults: ViewedMockTestResults,
    private val answerCleanup: MockTestAnswerCleanup,
    credits: CreditUseCase
) : ViewModel() {
    val pricing = PricingStateHolder(viewModelScope, credits)
    private var lastSelection: RecentMockTest? = null

    fun cleanUpSubmittedRecordings() = viewModelScope.launch {
        answerCleanup.discardConfirmedAnswers()
    }

    internal val recentSession = flow<RecentMockTest?> {
        if (lastSelection?.let { it.action == SessionAction.Result && viewedResults.contains(it.id) } == true) {
            lastSelection = null
        }
        emit(lastSelection)
        while (true) {
            val selection = findRecentSession()
            lastSelection = selection
            emit(selection)
            if (selection?.action != SessionAction.Processing) break
            delay(30_000)
        }
    }.retryWhen { error, _ ->
        when (error) {
            AppException.NetworkUnavailable, AppException.ServiceTimeout,
            AppException.InternalServer, AppException.MaintenanceMode,
            is AppException.TooManyRequests, AppException.ExternalService -> {
                delay(30_000)
                true
            }
            else -> false
        }
    }.catch { error ->
        Log.w("MockTestSelectionVM", "Could not load recent session", error)
        lastSelection = null
        emit(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), null)

    private suspend fun findRecentSession(): RecentMockTest? {
        mockTests.getActiveSpeakingSession()?.toRecentMockTest(SessionAction.Resume)?.let { return it }

        var page = 1
        while (true) {
            val history = mockTests.getSpeakingSessions(page, limit = 50)
            val selection = history.items.firstNotNullOfOrNull { session ->
                when (session.status) {
                    SpeakingSessionStatus.PROCESSING -> session.toRecentMockTest(SessionAction.Processing)
                    SpeakingSessionStatus.COMPLETED -> session.toRecentMockTest(SessionAction.Result)
                        ?.takeUnless { viewedResults.contains(it.id) }
                    else -> null
                }
            }
            if (selection != null || !history.pagination.hasNext) return selection
            page++
        }
    }

    private fun SpeakingSession.toRecentMockTest(action: SessionAction): RecentMockTest? =
        type?.takeUnless { it.isLevelTest }?.let { mode -> RecentMockTest(id, mode, action, result?.overall) }
}
