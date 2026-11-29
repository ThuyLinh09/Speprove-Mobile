package com.example.speprove.presentation.screens.mockTestHistory.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionResult
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.screens.mockTestHistory.MockTestHistoryUiState
import com.example.speprove.presentation.common.components.SkeletonCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockTestHistoryBody(
    state: MockTestHistoryUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onResume: (SpeakingSession) -> Unit,
    onViewResult: (SpeakingSession) -> Unit,
    onRetrySession: (String) -> Unit
) {
    val loadMoreLabel = stringResource(R.string.load_more)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.mock_test_history_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (val request = state.mockTestHistoryState) {

                UiRequestState.Idle,
                UiRequestState.Loading -> item("loading") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(4) {
                            SkeletonCard(height = 112.dp, showLeading = false)
                        }
                    }
                }

                is UiRequestState.Error -> item("error") {
                    HistoryError(
                        message = stringResource(ErrorMessageProvider.get(request.exception)),
                        onRetry = onRetry
                    )
                }

                UiRequestState.Success -> {
                    item("header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(
                                    R.string.mock_test_history_count,
                                    state.mockTestHistoryTotal
                                ),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            TextButton(
                                onClick = onRefresh,
                                enabled = !state.mockTestHistoryLoadingMore
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(stringResource(R.string.refresh))
                            }
                        }
                    }

                    if (state.mockTestHistory.isEmpty()) {
                        item("empty") {
                            EmptyMockTestHistory()
                        }
                    }

                    items(
                        state.mockTestHistory,
                        key = { it.id }
                    ) { session ->
                        MockTestHistoryCard(
                            session = session,
                            onResume = { onResume(session) },
                            onViewResult = { onViewResult(session) },
                            onRetry = { onRetrySession(session.id) },
                            isRetrying = state.retryState == UiRequestState.Loading && state.retryingSessionId == session.id,
                            canRetry = state.retryState != UiRequestState.Loading
                        )
                    }

                    loadMoreFooter(
                        hasNext = state.mockTestHistoryHasNext,
                        onLoadMore = onLoadMore,
                        isLoading = state.mockTestHistoryLoadingMore,
                        errorMessage = state.mockTestHistoryLoadMoreError,
                        key = "mock-test-pagination",
                        loadMoreLabel = loadMoreLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyMockTestHistory() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.mock_test_history_empty), textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HistoryError(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    name = "Mock Test History"
)
@Composable
private fun MockTestHistoryBodyPreview() {
    MaterialTheme {
        MockTestHistoryBody(
            state = MockTestHistoryUiState(
                mockTestHistoryState = UiRequestState.Success,
                mockTestHistory = listOf(
                    SpeakingSession(
                        id = "session_001",
                        userId = "user_001",
                        forecastId = "forecast_001",
                        voiceId = "voice_001",
                        type = "mock_p1",
                        status = 3,
                        result = SpeakingSessionResult(
                            fluency = 7.0,
                            lexical = 8.0,
                            grammar = 7.5,
                            pronunciation = 7.5,
                            overall = 7.5
                        ),
                        startedAt = "2026-11-01T08:30:00.000Z",
                        finishedAt = "2026-11-01T08:45:00.000Z",
                        refundedAt = null,
                        scoringQueuedAt = null,
                        retryCount = 0
                    ),

                    SpeakingSession(
                        id = "session_002",
                        userId = "user_001",
                        forecastId = "forecast_002",
                        voiceId = "voice_002",
                        type = "full_test",
                        status = 3,
                        result = SpeakingSessionResult(
                            fluency = 6.5,
                            lexical = 6.5,
                            grammar = 6.0,
                            pronunciation = 7.0,
                            overall = 6.5
                        ),
                        startedAt = "2026-10-30T09:00:00.000Z",
                        finishedAt = "2026-10-30T09:20:00.000Z",
                        refundedAt = null,
                        scoringQueuedAt = null,
                        retryCount = 0
                    ),

                    SpeakingSession(
                        id = "session_003",
                        userId = "user_001",
                        forecastId = "forecast_003",
                        voiceId = "voice_001",
                        type = "mock_p2",
                        status = 0,
                        result = null,
                        startedAt = "2026-10-29T14:00:00.000Z",
                        finishedAt = null,
                        refundedAt = null,
                        scoringQueuedAt = null,
                        retryCount = 0
                    ),

                    SpeakingSession(
                        id = "session_004",
                        userId = "user_001",
                        forecastId = "forecast_004",
                        voiceId = "voice_002",
                        type = "mock_p3",
                        status = 4,
                        result = null,
                        startedAt = "2026-10-28T10:00:00.000Z",
                        finishedAt = null,
                        refundedAt = "2026-10-28T10:05:00.000Z",
                        scoringQueuedAt = null,
                        retryCount = 1
                    )
                ),
                mockTestHistoryTotal = 4,
                mockTestHistoryHasNext = true,
                mockTestHistoryLoadingMore = false,
                mockTestHistoryLoadMoreError = null
            ),
            onBack = {},
            onRetry = {},
            onRefresh = {},
            onLoadMore = {},
            onResume = {},
            onViewResult = {},
            onRetrySession = {}
        )
    }
}
