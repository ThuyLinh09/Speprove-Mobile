package com.example.speprove.presentation.screens.mockTestHistory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.screens.mockTestHistory.components.MockTestHistoryBody
import com.example.speprove.data.remote.dto.mockTest.SpeakingSessionResponse
import com.example.speprove.domain.models.speakingSession.SpeakingSession

@Composable
fun MockTestHistoryScreen(
    mockTestHistoryVM: MockTestHistoryVM = hiltViewModel(),
    onBack: () -> Unit,
    onResume: (SpeakingSession) -> Unit,
    onViewResult: (SpeakingSession) -> Unit
){
    val state by mockTestHistoryVM.uiState.collectAsStateWithLifecycle()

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

    state.retryError?.let { message ->
        AlertDialog(
            onDismissRequest = mockTestHistoryVM::dismissRetryError,
            title = { Text("Không thể chấm lại") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = mockTestHistoryVM::dismissRetryError) { Text("Đóng") }
            }
        )
    }
}

