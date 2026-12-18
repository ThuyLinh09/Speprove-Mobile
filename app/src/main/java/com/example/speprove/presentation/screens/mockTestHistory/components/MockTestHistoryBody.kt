package com.example.speprove.presentation.screens.mockTestHistory.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionResult
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.common.components.EmptyHistoryCard
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.screens.mockTestHistory.MockTestHistoryUiState
import com.example.speprove.presentation.ui.theme.HistoryItemSpacing
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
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
    val history = state.history
    val sessions = history.items
    val loading = history.isLoading
    val retrying = state.retryState == UiRequestState.Loading
    val error = history.error ?: state.sessionRefreshError
    val showCount = sessions.isNotEmpty() || history.requestState == UiRequestState.Success

    Scaffold(
        topBar = {
            ToolBarComponent(title = stringResource(R.string.mock_test_history_title), onBackPress = onBack)
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = loading && sessions.isNotEmpty(),
            onRefresh = {
                if (!loading && !retrying && !history.isLoadingMore) onRefresh()
            },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(HistoryItemSpacing)
            ) {
                if (showCount) {
                    item("count") {
                        Text(
                            stringResource(R.string.mock_test_history_count, history.total),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                when {
                    sessions.isEmpty() && (loading || history.requestState == UiRequestState.Idle) -> {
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
                        canRetry = !retrying && history.requestState == UiRequestState.Success
                    )
                }
                loadMoreFooter(
                    hasNext = history.hasNext && history.requestState == UiRequestState.Success,
                    onLoadMore = onLoadMore,
                    isLoading = history.isLoadingMore,
                    error = history.loadMoreError,
                    key = "mock-test-pagination"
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
        type = SpeakingSessionType.FULL_TEST,
        status = SpeakingSessionStatus.COMPLETED,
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
        pending.copy(id = "2", type = SpeakingSessionType.MOCK_PART_1, status = SpeakingSessionStatus.IN_PROGRESS, startedAt = "2026-10-30T09:00:00Z"),
        pending.copy(id = "3", type = SpeakingSessionType.MOCK_PART_2, status = SpeakingSessionStatus.PROCESSING, startedAt = "2026-10-29T09:15:00Z"),
        pending.copy(id = "4", type = SpeakingSessionType.MOCK_PART_3, status = SpeakingSessionStatus.FAILED, startedAt = "2026-10-28T09:00:00Z"),
        pending.copy(id = "5", status = SpeakingSessionStatus.FAILED, startedAt = "2026-10-27T09:00:00Z", refundedAt = "2026-10-27T09:30:00Z"),
        pending.copy(id = "6", type = SpeakingSessionType.MOCK_PART_2, status = SpeakingSessionStatus.NOT_STARTED, startedAt = null)
    )

    SpeproveTheme {
        MockTestHistoryBody(
            state = MockTestHistoryUiState(
                history = PagedListState(filter = Unit, items = sessions, total = sessions.size, hasLoaded = true)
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
