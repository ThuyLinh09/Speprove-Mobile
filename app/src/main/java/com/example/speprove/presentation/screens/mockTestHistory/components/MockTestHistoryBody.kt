package com.example.speprove.presentation.screens.mockTestHistory.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionResult
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.EmptyHistoryCard
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.screens.mockTestHistory.HistorySessionStatus
import com.example.speprove.presentation.screens.mockTestHistory.MockTestHistoryUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockTestHistoryBody(
    state: MockTestHistoryUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onResume: (SpeakingSession) -> Unit,
    onViewResult: (SpeakingSession) -> Unit,
    onRetrySession: (String) -> Unit
) {
    val sessions = state.mockTestHistory
    val loading = state.mockTestHistoryState == UiRequestState.Loading
    val retrying = state.retryState == UiRequestState.Loading
    val error = (state.mockTestHistoryState as? UiRequestState.Error)?.exception ?: state.sessionRefreshError
    val loadMoreLabel = stringResource(R.string.load_more)
    val showCount = sessions.isNotEmpty() || state.mockTestHistoryState == UiRequestState.Success

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.mock_test_history_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
        PullToRefreshBox(
            isRefreshing = loading && sessions.isNotEmpty(),
            onRefresh = {
                if (!loading && !retrying && !state.mockTestHistoryLoadingMore) onRefresh()
            },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showCount) {
                    item("count") {
                        Text(
                            stringResource(R.string.mock_test_history_count, state.mockTestHistoryTotal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                when {
                    sessions.isEmpty() && (loading || state.mockTestHistoryState == UiRequestState.Idle) -> {
                        items(4, key = { "skeleton-$it" }) { SkeletonCard(height = 106.dp, showLeading = false) }
                    }
                    error != null -> item("error") {
                        Column {
                            Text(
                                stringResource(ErrorMessageProvider.get(error)),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            TextButton(onClick = onRefresh) { Text(stringResource(R.string.retry)) }
                        }
                    }
                    sessions.isEmpty() -> {
                        item("empty") {
                            EmptyHistoryCard(stringResource(R.string.mock_test_history_empty))
                        }
                    }
                }
                items(sessions, key = { it.id }) { session ->
                    MockTestHistoryCard(
                        session = session,
                        onResume = { onResume(session) },
                        onViewResult = { onViewResult(session) },
                        onRetry = { onRetrySession(session.id) },
                        isRetrying = retrying && state.retryingSessionId == session.id,
                        canRetry = !retrying && state.mockTestHistoryState == UiRequestState.Success
                    )
                }
                loadMoreFooter(
                    hasNext = state.mockTestHistoryHasNext && state.mockTestHistoryState == UiRequestState.Success,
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

@Preview(name = "Light", widthDp = 393, heightDp = 852)
@Preview(name = "Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Narrow", widthDp = 320, heightDp = 760, fontScale = 1.2f)
@Composable
private fun MockTestHistoryBodyPreview() {
    val session = SpeakingSession(
        id = "1",
        userId = "user",
        forecastId = "forecast",
        voiceId = null,
        type = "full_test",
        status = HistorySessionStatus.COMPLETED,
        result = SpeakingSessionResult(
            fluency = 7.0, lexical = 8.0, grammar = 7.5, pronunciation = 7.5, overall = 7.5
        ),
        startedAt = "2026-11-01T08:30:00.000Z",
        finishedAt = "2026-11-01T08:45:00.000Z",
        refundedAt = null,
        scoringQueuedAt = null,
        retryCount = 0
    )
    val pending = session.copy(result = null, finishedAt = null)
    val sessions = listOf(
        session,
        pending.copy(id = "2", type = "mock_p1", status = HistorySessionStatus.IN_PROGRESS, startedAt = "2026-10-30T09:00:00Z"),
        pending.copy(id = "3", type = "mock_p2", status = HistorySessionStatus.PROCESSING, startedAt = "2026-10-29T09:15:00Z"),
        pending.copy(id = "4", type = "mock_p3", status = HistorySessionStatus.FAILED, startedAt = "2026-10-28T09:00:00Z"),
        pending.copy(id = "5", status = HistorySessionStatus.FAILED, startedAt = "2026-10-27T09:00:00Z", refundedAt = "2026-10-27T09:30:00Z"),
        pending.copy(id = "6", type = "mock_p2", status = HistorySessionStatus.NOT_STARTED, startedAt = null)
    )

    SpeproveTheme {
        MockTestHistoryBody(
            state = MockTestHistoryUiState(
                mockTestHistoryState = UiRequestState.Success,
                mockTestHistory = sessions,
                mockTestHistoryTotal = sessions.size
            ),
            onBack = {},
            onRefresh = {},
            onLoadMore = {},
            onResume = {},
            onViewResult = {},
            onRetrySession = {}
        )
    }
}
