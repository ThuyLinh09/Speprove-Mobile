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
        val cleanup = mockTestHistoryVM.cleanUpSubmittedRecordings()
        onPauseOrDispose { cleanup.cancel() }
    }

    MockTestHistoryBody(
        state = state,
        onBack = onBack,
        onRetry = mockTestHistoryVM::loadMockTestHistory,
        onRefresh = mockTestHistoryVM::loadMockTestHistory,
        onLoadMore = mockTestHistoryVM::loadMoreMockTestHistory,
        onResume = onResume,
        onViewResult = onViewResult,
        onRetrySession = mockTestHistoryVM::retrySpeakingSession
    )

    (state.retryState as? UiRequestState.Error)?.let { error ->
        AlertDialog(
            onDismissRequest = mockTestHistoryVM::dismissRetryError,
            title = { Text("Không thể chấm lại") },
            text = { Text(stringResource(ErrorMessageProvider.get(error.exception))) },
            confirmButton = {
                TextButton(onClick = mockTestHistoryVM::dismissRetryError) { Text("Đóng") }
            }
        )
    }
}

