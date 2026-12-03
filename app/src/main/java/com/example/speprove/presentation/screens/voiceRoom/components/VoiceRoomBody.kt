package com.example.speprove.presentation.screens.voiceRoom.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.components.voiceRoom.labelRes
import com.example.speprove.presentation.common.components.voiceRoom.VoiceRoomCard
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomHost
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoomStatus
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AutoLoadMoreFooter
import com.example.speprove.presentation.common.components.FilterOption
import com.example.speprove.presentation.common.components.ListResultHeader
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SearchFilterBar
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomFilter
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.launch

@Composable
fun VoiceRoomBody(
    state: VoiceRoomUiState,
    onSearch: (String) -> Unit = {},
    onTopicTypeChange: (VoiceRoomTopicType?) -> Unit = {},
    onLevelChange: (VoiceRoomLevel?) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onCreateRoom: () -> Unit = {},
    onJoinRoom: (VoiceRoom) -> Unit = {}
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val resetScroll = { scope.launch { listState.scrollToItem(0) } }
    val refreshing = state.roomsState == UiRequestState.Loading
    val filtered = state.search.isNotBlank() || state.filter != VoiceRoomFilter()
    val topicOptions = listOf(FilterOption<VoiceRoomTopicType?>(null, stringResource(R.string.voice_room_all_topics))) +
        VoiceRoomTopicType.entries.map { FilterOption<VoiceRoomTopicType?>(it, stringResource(it.labelRes())) }
    val levelOptions = listOf(FilterOption<VoiceRoomLevel?>(null, stringResource(R.string.voice_room_all_levels))) +
        VoiceRoomLevel.entries.filter { it != VoiceRoomLevel.ALL }
            .map { FilterOption<VoiceRoomLevel?>(it, stringResource(it.labelRes())) }

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.voice_room_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = onCreateRoom, enabled = !state.isBusy) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.voice_room_create), modifier = Modifier.padding(start = 6.dp))
                }
            }
            SearchFilterBar(
                query = state.search,
                onQueryChange = { resetScroll(); onSearch(it) },
                options = emptyList(),
                selectedFilter = Unit,
                onFilterChange = {},
                placeholder = stringResource(R.string.voice_room_search)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoiceRoomDropdown(
                    options = topicOptions,
                    selected = state.filter.topicType,
                    onSelected = { resetScroll(); onTopicTypeChange(it) },
                    modifier = Modifier.weight(1f)
                )
                VoiceRoomDropdown(
                    options = levelOptions,
                    selected = state.filter.level,
                    onSelected = { resetScroll(); onLevelChange(it) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (state.realtimeState is UiRequestState.Error) {
                Text(stringResource(R.string.voice_room_sync_offline),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ListResultHeader(
                resultText = if (state.roomsState == UiRequestState.Success)
                    stringResource(R.string.voice_room_count, state.total) else null,
                onRefresh = { resetScroll(); onRefresh() },
                refreshEnabled = !refreshing && !state.loadingMore
            )
        }
        if ((refreshing && state.rooms.isNotEmpty()) ||
            (state.joinState == UiRequestState.Loading && !state.showCreateDialog && state.pinRoom == null)
        ) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.rooms.isEmpty() && (refreshing || state.roomsState == UiRequestState.Idle)) {
                items(4, key = { "skeleton-$it" }) { SkeletonCard(height = 156.dp, showLeading = true) }
            }
            val error = state.roomsState as? UiRequestState.Error
            if (error != null) {
                item(key = "error") {
                    ListStateMessage(
                        message = stringResource(ErrorMessageProvider.get(error.exception)),
                        actionLabel = stringResource(R.string.retry),
                        onAction = { resetScroll(); onRefresh() },
                        isError = true
                    )
                }
            }
            if (state.roomsState == UiRequestState.Success && state.rooms.isEmpty() &&
                !state.hasNext && !state.loadingMore
            ) {
                item(key = "empty") {
                    ListStateMessage(
                        message = stringResource(if (filtered) R.string.voice_room_empty_filter else R.string.voice_room_empty),
                        actionLabel = if (filtered) stringResource(R.string.voice_room_clear_filters) else null,
                        onAction = { resetScroll(); onClearFilters() }
                    )
                }
            }
            items(state.rooms, key = { "room-${it.id}" }) { room ->
                VoiceRoomCard(room, enabled = !state.isBusy, onClick = { onJoinRoom(room) })
            }
            if (state.roomsState == UiRequestState.Success &&
                (state.hasNext || state.loadingMore || state.loadMoreError != null)
            ) {
                item(key = "pagination") {
                    AutoLoadMoreFooter(
                        hasNext = state.hasNext,
                        isLoading = state.loadingMore,
                        errorMessage = state.loadMoreError?.let { stringResource(ErrorMessageProvider.get(it)) },
                        onLoadMore = onLoadMore
                    )
                }
            }
        }
    }
}

@Preview(name = "Voice rooms · Light", widthDp = 393, heightDp = 780, showBackground = true)
@Preview(name = "Voice rooms · Dark", widthDp = 393, heightDp = 780, showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Voice rooms · Narrow", widthDp = 320, heightDp = 700, fontScale = 1.2f, showBackground = true)
@Composable
private fun VoiceRoomBodyPreview() {
    val room = VoiceRoom(
        id = "1", title = "Luyện IELTS Speaking Part 2 cùng nhau",
        topicType = VoiceRoomTopicType.PART_2, level = VoiceRoomLevel.INTERMEDIATE,
        maxParticipants = 4, isPrivate = false,
        host = VoiceRoomHost("host-1", "Nguyễn Minh", null),
        status = VoiceRoomStatus.ACTIVE, currentParticipants = 2, members = emptyList(),
        speakingPolicy = VoiceRoomPolicy.ALL, questionPinPolicy = VoiceRoomPolicy.HOST_ONLY,
        createdAt = "2026-12-03T08:00:00Z"
    )
    SpeproveTheme {
        VoiceRoomBody(
            state = VoiceRoomUiState(
                roomsState = UiRequestState.Success,
                total = 2,
                rooms = listOf(room, room.copy(id = "2", title = "Trò chuyện cuối ngày", isPrivate = true,
                    topicType = VoiceRoomTopicType.FREE_TALK, currentParticipants = 4))
            )
        )
    }
}
