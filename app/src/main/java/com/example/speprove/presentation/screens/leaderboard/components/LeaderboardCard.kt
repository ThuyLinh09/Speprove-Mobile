package com.example.speprove.presentation.screens.leaderboard.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.attempt.LeaderboardEntry
import com.example.speprove.presentation.common.components.ProfileAvatar
import com.example.speprove.presentation.common.components.attempt.CriteriaScores
import com.example.speprove.presentation.common.components.attempt.OverallBand
import com.example.speprove.presentation.common.components.audio.HistoryRecordingPlayback
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.utils.toDisplayDateTime
import com.example.speprove.presentation.ui.theme.CardPadding

@Composable
internal fun LeaderboardCard(
    entry: LeaderboardEntry,
    rank: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    playback: AudioPlayerState,
    playbackErrorUrl: String?,
    onPlay: () -> Unit,
    onSeek: (Int) -> Unit
) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceBright, border = cardBorder()) {
        Column(Modifier.fillMaxWidth()) {
            LeaderboardCardHeader(entry, rank, expanded, onToggle)
            if (expanded) {
                LeaderboardCardDetails(entry, playback, playbackErrorUrl, onPlay, onSeek)
            }
        }
    }
}

@Composable
private fun LeaderboardCardHeader(
    entry: LeaderboardEntry,
    rank: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val name = entry.fullName ?: stringResource(R.string.leaderboard_anonymous)
    val rankLabel = stringResource(R.string.leaderboard_rank, rank)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(CardPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            rank.toString(),
            modifier = Modifier.semantics { contentDescription = rankLabel },
            style = MaterialTheme.typography.titleMedium,
            color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        ProfileAvatar(
            displayName = name,
            model = entry.avatar,
            modifier = Modifier.size(40.dp),
            initialStyle = MaterialTheme.typography.labelLarge
        )
        Column(Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                OverallBand(entry.scores.overall)
            }
            Text(
                entry.createdAt.toDisplayDateTime(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LeaderboardCardDetails(
    entry: LeaderboardEntry,
    playback: AudioPlayerState,
    playbackErrorUrl: String?,
    onPlay: () -> Unit,
    onSeek: (Int) -> Unit
) {
    HorizontalDivider()
    Column(Modifier.padding(CardPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HistoryRecordingPlayback(entry.audioUrl, playback, playbackErrorUrl, onPlay, onSeek)
        CriteriaScores(
            fluency = entry.scores.fluency,
            pronunciation = entry.scores.pronunciation,
            lexical = entry.scores.lexical,
            grammar = entry.scores.grammar
        )
        entry.transcript?.let { transcript ->
            HorizontalDivider()
            Text(stringResource(R.string.leaderboard_transcript), style = MaterialTheme.typography.titleSmall)
            Text(transcript, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
