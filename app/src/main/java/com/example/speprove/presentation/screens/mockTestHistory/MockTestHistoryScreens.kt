package com.example.speprove.presentation.screens.mockTestHistory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.screens.mockTestHistory.components.MockTestHistoryBody

@Composable
fun MockTestHistoryScreen(
    mockTestHistoryVM: MockTestHistoryVM = hiltViewModel(),
    onBack: () -> Unit
){
    val state by mockTestHistoryVM.uiState.collectAsStateWithLifecycle()

    MockTestHistoryBody(
        state = state,
        onBack = onBack,
        onRetry = mockTestHistoryVM::loadMockTestHistory,
        onRefresh = mockTestHistoryVM::loadMockTestHistory,
        onLoadMore = mockTestHistoryVM::loadMoreMockTestHistory
    )
}

