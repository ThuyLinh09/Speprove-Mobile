package com.example.speprove.presentation.screens.voiceRoom.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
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
    onLoadMore: () -> Unit = {}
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
            Text(
                text = stringResource(R.string.voice_room_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            SearchFilterBar(
                query = state.search,
                onQueryChange = { resetScroll(); onSearch(it) },
                options = emptyList(),
                selectedFilter = Unit,
                onFilterChange = {},
                placeholder = stringResource(R.string.voice_room_search)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoomFilterDropdown(
                    options = topicOptions,
                    selected = state.filter.topicType,
                    onSelected = { resetScroll(); onTopicTypeChange(it) },
                    modifier = Modifier.weight(1f)
                )
                RoomFilterDropdown(
                    options = levelOptions,
                    selected = state.filter.level,
                    onSelected = { resetScroll(); onLevelChange(it) },
                    modifier = Modifier.weight(1f)
                )
            }
            ListResultHeader(
                resultText = if (state.roomsState == UiRequestState.Success)
                    stringResource(R.string.voice_room_count, state.total) else null,
                onRefresh = { resetScroll(); onRefresh() },
                refreshEnabled = !refreshing && !state.loadingMore
            )
        }
        if (refreshing && state.rooms.isNotEmpty()) {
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
            items(state.rooms, key = { "room-${it.id}" }) { room -> VoiceRoomCard(room) }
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

@Composable
private fun <T> RoomFilterDropdown(
    options: List<FilterOption<T>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Text(
                text = options.firstOrNull { it.value == selected }?.label.orEmpty(),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = { expanded = false; onSelected(option.value) },
                    trailingIcon = {
                        if (option.value == selected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                )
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
