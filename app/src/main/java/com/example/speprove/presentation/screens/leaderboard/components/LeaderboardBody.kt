package com.example.speprove.presentation.screens.leaderboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.EmptyHistoryCard
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.screens.leaderboard.LeaderboardUiState
import com.example.speprove.presentation.ui.theme.HistoryItemSpacing
import com.example.speprove.presentation.ui.theme.screenListPadding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LeaderboardBody(
    state: LeaderboardUiState,
    playback: AudioPlayerState,
    onBack: () -> Unit,
    onSelectBand: (Int) -> Unit,
    onRefresh: () -> Unit,
    onToggleEntry: (String) -> Unit,
    onPlay: () -> Unit,
    onSeek: (Int) -> Unit
) {
    Scaffold(topBar = {
        ToolBarComponent(stringResource(R.string.leaderboard_title), onBack)
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            LeaderboardBandSelector(state.band, onSelectBand)
            key(state.band) {
                PullToRefreshBox(
                    isRefreshing = state.request == UiRequestState.Loading && state.entries.isNotEmpty(),
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = screenListPadding(),
                        verticalArrangement = Arrangement.spacedBy(HistoryItemSpacing)
                    ) {
                        item {
                            Text(
                                stringResource(R.string.leaderboard_top_band, state.band),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val request = state.request
                        when {
                            request is UiRequestState.Error -> item {
                                ListStateMessage(
                                    message = stringResource(ErrorMessageProvider.get(request.exception)),
                                    actionLabel = stringResource(R.string.retry),
                                    onAction = onRefresh,
                                    isError = true
                                )
                            }
                            state.entries.isEmpty() && request == UiRequestState.Loading ->
                                items(3) { SkeletonCard(height = 84.dp, showLeading = true) }
                            state.entries.isEmpty() -> item {
                                EmptyHistoryCard(
                                    message = stringResource(R.string.leaderboard_empty),
                                    icon = ImageVector.vectorResource(R.drawable.ic_trophy),
                                    iconTint = Color.Unspecified
                                )
                            }
                            else -> itemsIndexed(state.entries, key = { _, entry -> entry.id }) { index, entry ->
                                LeaderboardCard(
                                    entry = entry,
                                    rank = index + 1,
                                    expanded = entry.id == state.expandedId,
                                    onToggle = { onToggleEntry(entry.id) },
                                    playback = playback,
                                    playbackErrorUrl = state.playbackErrorUrl,
                                    onPlay = onPlay,
                                    onSeek = onSeek
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
