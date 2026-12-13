package com.example.speprove.presentation.screens.practiceHistory.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.screens.practiceHistory.PracticeHistoryUiState
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.common.components.EmptyHistoryCard
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.common.components.attempt.AttemptCard
import com.example.speprove.presentation.common.components.audio.AudioPlayback
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeHistoryBody(
    state: PracticeHistoryUiState,
    history: PagedListState<Attempt, String>,
    onAttemptItemClick: (String) -> Unit,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onRetryAttempt: (String) -> Unit,
) {
    val horizontalPadding = 12.dp
    val listState = rememberLazyListState()
    val loadMore by rememberUpdatedState(onLoadMore)
    val canLoadMore = history.hasNext && !history.isLoading && !history.isLoadingMore &&
        history.error == null && history.loadMoreError == null
    LaunchedEffect(listState, history.page, history.items.size, canLoadMore) {
        if (!canLoadMore || history.items.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
            lastVisible != null && lastVisible >= history.items.lastIndex - 2
        }.collect { nearEnd ->
            if (nearEnd) loadMore()
        }
    }

    val loadMoreError = history.loadMoreError?.let { stringResource(ErrorMessageProvider.get(it)) }
    PullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        isRefreshing = history.hasLoaded && history.isLoading,
        onRefresh = onRefresh
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!history.hasLoaded && history.error == null) {
                items(3) {
                    SkeletonCard(height = 130.dp, showLeading = false)
                }
            }
            history.error?.let { error ->
                item("history-error") {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(ErrorMessageProvider.get(error)),
                            color = MaterialTheme.colorScheme.error
                        )
                        TextButton(onClick = onRefresh) { Text(stringResource(R.string.retry)) }
                    }
                }
            }
            if (history.items.isEmpty() && history.hasLoaded && history.error == null) {
                item("history-empty") {
                    EmptyHistoryCard(message = stringResource(R.string.practice_history_empty))
                }
            }
            items(items = history.items, key = { it.id }) { result ->
                AttemptCard(
                    attempt = result,
                    detailAttempt = state.selectedAttempt,
                    isExpanded = state.expandedId == result.id,
                    onClick = { onAttemptItemClick(result.id) },
                    onWordClick = onWordClick,
                    onIssueClick = onIssueClick,
                    audioPlayerState = state.audioPlayerState,
                    onAudioClick = onAudioClick,
                    onSeekTo = onSeekTo,
                    detailState = state.attemptDetailState,
                    onRetryDetail = { onRetryAttempt(result.id) },
                    useCompactEvaluationTabs = true,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceBright,
                    border = null,
                    showProcessingStatusInBandSlot = true,
                    detailHorizontalPadding = horizontalPadding,
                    headerHorizontalPadding = horizontalPadding,
                    recordingPlayback = { attempt ->
                        HistoryRecordingPlayback(
                            audioUrl = attempt.audioUrl,
                            audioPlayerState = state.audioPlayerState,
                            playbackErrorUrl = state.recordedPlaybackErrorUrl,
                            onAudioClick = onAudioClick,
                            onSeekTo = onSeekTo
                        )
                    }
                )
            }

            loadMoreFooter(
                hasNext = false,
                onLoadMore = onLoadMore,
                isLoading = history.isLoadingMore,
                errorMessage = loadMoreError
            )
        }
    }
}

@Composable
private fun HistoryRecordingPlayback(
    audioUrl: String?,
    audioPlayerState: AudioPlayerState,
    playbackErrorUrl: String?,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit
) {
    val player = audioPlayerState.takeIf { audioUrl != null && it.url == audioUrl }
    val hasError = audioUrl != null && (playbackErrorUrl == audioUrl || player?.error == true)
    val playback = player?.takeUnless { hasError } ?: AudioPlayerState()

    Column(Modifier.fillMaxWidth()) {
        AudioPlayback(
            currentPosition = playback.currentPosition,
            duration = playback.duration,
            isPlaying = playback.isPlaying,
            isLoading = playback.isLoading,
            onAudioClick = onAudioClick,
            onSeekTo = onSeekTo,
            enabled = audioUrl != null,
            modifier = Modifier.fillMaxWidth()
        )
        if (hasError) {
            Spacer(Modifier.height(6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.extendedColors.issueMajorBackground,
                contentColor = MaterialTheme.extendedColors.issueMajorText
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.practice_history_recording_error),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(
                        onClick = onAudioClick,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.extendedColors.issueMajorText
                        )
                    ) { Text(stringResource(R.string.retry)) }
                }
            }
            Spacer(Modifier.height(8.dp))
        } else if (audioUrl == null) {
            Text(
                text = stringResource(R.string.practice_history_recording_unavailable),
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(name = "History recording - Light", widthDp = 360)
@Preview(name = "History recording - Dark", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HistoryRecordingPlaybackPreview() {
    val recordingUrl = "https://example.com/recording.mp3"
    SpeproveTheme {
        Surface {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                HistoryRecordingPlayback(
                    audioUrl = recordingUrl,
                    audioPlayerState = AudioPlayerState(
                        url = recordingUrl,
                        currentPosition = 5_000,
                        duration = 15_000
                    ),
                    playbackErrorUrl = null,
                    onAudioClick = {},
                    onSeekTo = {}
                )
                HistoryRecordingPlayback(
                    audioUrl = recordingUrl,
                    audioPlayerState = AudioPlayerState(url = recordingUrl, error = true),
                    playbackErrorUrl = recordingUrl,
                    onAudioClick = {},
                    onSeekTo = {}
                )
                HistoryRecordingPlayback(
                    audioUrl = null,
                    audioPlayerState = AudioPlayerState(),
                    playbackErrorUrl = null,
                    onAudioClick = {},
                    onSeekTo = {}
                )
            }
        }
    }
}
