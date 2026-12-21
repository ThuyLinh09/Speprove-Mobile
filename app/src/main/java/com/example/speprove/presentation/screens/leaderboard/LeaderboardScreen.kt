package com.example.speprove.presentation.screens.leaderboard

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.attempt.AttemptSummary
import com.example.speprove.domain.models.attempt.LeaderboardEntry
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.leaderboard.components.LeaderboardBody
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun LeaderboardScreen(onBack: () -> Unit, viewModel: LeaderboardVM = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        onStopOrDispose { viewModel.stopPlayback() }
    }
    LeaderboardBody(
        state = state,
        playback = playback,
        onBack = onBack,
        onSelectBand = viewModel::selectBand,
        onRefresh = viewModel::refresh,
        onToggleEntry = viewModel::toggleEntry,
        onPlay = viewModel::togglePlayback,
        onSeek = viewModel::seekTo
    )
}

@Preview(name = "Bảng vàng · Sáng", widthDp = 393, heightDp = 800)
@Preview(name = "Bảng vàng · Tối", widthDp = 360, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LeaderboardPreview() {
    var band by remember { mutableStateOf(7) }
    var expandedId by remember { mutableStateOf<String?>("0") }
    val entries = remember(band) {
        val names = if (band == 8) emptyList() else listOf("Nguyễn Minh Anh", "Trần Gia Bảo", "Lê Hoàng Yến", "Phạm Hải")
        names.mapIndexed { index, name ->
            val score = if (index < 2) band + 0.5 else band.toDouble()
            LeaderboardEntry(
                id = index.toString(),
                fullName = name,
                avatar = null,
                scores = AttemptSummary(score, score, score + 0.5, score, score - 0.5),
                audioUrl = "preview://recording/$index",
                transcript = "I usually cycle to the park on Sunday mornings. It's a quiet place to read and catch up with friends.",
                createdAt = "2026-12-20T09:30:00Z"
            )
        }
    }
    SpeproveTheme {
        LeaderboardBody(
            state = LeaderboardUiState(band, entries, expandedId, request = UiRequestState.Success),
            playback = AudioPlayerState(url = "preview://recording/$expandedId", currentPosition = 8_000, duration = 32_000),
            onBack = {},
            onSelectBand = { band = it },
            onRefresh = {},
            onToggleEntry = { expandedId = if (expandedId == it) null else it },
            onPlay = {},
            onSeek = {}
        )
    }
}
