package com.example.speprove.presentation.screens.mockTestHistory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.screens.mockTestHistory.components.MockTestHistoryBody
import com.example.speprove.R
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState

@Composable
fun MockTestHistoryScreen(
    mockTestHistoryVM: MockTestHistoryVM = hiltViewModel(),
    onBack: () -> Unit,
    onResume: (SpeakingSession) -> Unit,
    onViewResult: (SpeakingSession) -> Unit
){
    val state by mockTestHistoryVM.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(mockTestHistoryVM) {
        mockTestHistoryVM.refreshReturnedSession()
        val updates = mockTestHistoryVM.observeResults()
        val cleanup = mockTestHistoryVM.cleanUpSubmittedRecordings()
        onPauseOrDispose {
            updates.cancel()
            cleanup.cancel()
        }
    }

    MockTestHistoryBody(
        state = state,
        onBack = onBack,
        onRefresh = mockTestHistoryVM::loadMockTestHistory,
        onLoadMore = mockTestHistoryVM::loadMoreMockTestHistory,
        onResume = { session ->
            mockTestHistoryVM.onSessionOpened(session.id)
            onResume(session)
        },
        onViewResult = onViewResult,
        onRetrySession = mockTestHistoryVM::retrySpeakingSession
    )

    (state.retryState as? UiRequestState.Error)?.let { error ->
        AlertDialog(
            onDismissRequest = mockTestHistoryVM::dismissRetryError,
            title = { Text(stringResource(R.string.mock_test_history_retry_error)) },
            text = { Text(stringResource(ErrorMessageProvider.get(error.exception))) },
            confirmButton = {
                TextButton(onClick = mockTestHistoryVM::dismissRetryError) { Text(stringResource(R.string.close)) }
            }
        )
    }
}

