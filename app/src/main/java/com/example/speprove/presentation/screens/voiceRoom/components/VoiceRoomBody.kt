package com.example.speprove.presentation.screens.voiceRoom.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SearchFilterBar
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.screens.main.MainTopBar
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
    fun resetResultsScroll() {
        if (listState.firstVisibleItemIndex > 1) {
            scope.launch { listState.scrollToItem(1) }
        }
    }
    val refreshing = state.roomsState == UiRequestState.Loading
    val filtered = state.search.isNotBlank() || state.filter != VoiceRoomFilter()
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val topicOptions = listOf(FilterOption<VoiceRoomTopicType?>(null, stringResource(R.string.voice_room_all_topics))) +
        VoiceRoomTopicType.entries.map { FilterOption<VoiceRoomTopicType?>(it, stringResource(it.labelRes())) }
    val levelOptions = listOf(FilterOption<VoiceRoomLevel?>(null, stringResource(R.string.voice_room_all_levels))) +
        VoiceRoomLevel.entries.filter { it != VoiceRoomLevel.ALL }
            .map { FilterOption<VoiceRoomLevel?>(it, stringResource(it.labelRes())) }

    Box(Modifier.fillMaxSize().background(colors.background).imePadding()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = MainTabBottomPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "title") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.voice_room_title),
                        style = typography.headlineSmall,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    Button(
                        onClick = onCreateRoom,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.voice_room_create), modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
            item(key = "filters") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SearchFilterBar(
                            query = state.search,
                            onQueryChange = {
                                resetResultsScroll()
                                onSearch(it)
                            },
                            options = emptyList(),
                            selectedFilter = Unit,
                            onFilterChange = {},
                            placeholder = stringResource(R.string.voice_room_search)
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RoomFilterChip(
                                options = topicOptions,
                                selected = state.filter.topicType,
                                label = state.filter.topicType?.let { stringResource(it.labelRes()) }
                                    ?: stringResource(R.string.voice_room_topic_label),
                                onSelected = {
                                    resetResultsScroll()
                                    onTopicTypeChange(it)
                                }
                            )
                            RoomFilterChip(
                                options = levelOptions,
                                selected = state.filter.level,
                                label = state.filter.level?.let { stringResource(it.labelRes()) }
                                    ?: stringResource(R.string.voice_room_level_label),
                                onSelected = {
                                    resetResultsScroll()
                                    onLevelChange(it)
                                }
                            )
                        }
                    }
            }
            if (state.realtimeState is UiRequestState.Error) {
                item(key = "offline") {
                    Text(
                        stringResource(R.string.voice_room_sync_offline),
                        style = typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            item(key = "results") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.voice_room_list_title),
                        style = typography.titleMedium,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    if (state.roomsState == UiRequestState.Success) {
                        Text(
                            text = stringResource(R.string.voice_room_count, state.total),
                            style = typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onRefresh, enabled = !refreshing && !state.loadingMore) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                }
            }
            if (state.rooms.isEmpty() && (refreshing || state.roomsState == UiRequestState.Idle)) {
                items(4, key = { "skeleton-$it" }) { SkeletonCard(height = 156.dp, showLeading = true) }
            }
            val error = state.roomsState as? UiRequestState.Error
            if (error != null) {
                item(key = "error") {
                    ListStateMessage(
                        message = stringResource(ErrorMessageProvider.get(error.exception)),
                        actionLabel = stringResource(R.string.retry),
                        onAction = onRefresh,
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
                        onAction = onClearFilters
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
        val joiningFromList = state.joinState == UiRequestState.Loading &&
            !state.showCreateDialog && !state.showExistingRoomDialog && state.pinRoom == null
        if ((refreshing && state.rooms.isNotEmpty()) || joiningFromList) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun <T> RoomFilterChip(
    options: List<FilterOption<T?>>,
    selected: T?,
    label: String,
    onSelected: (T?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
            trailingIcon = {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        expanded = false
                        onSelected(option.value)
                    }
                )
            }
        }
    }
}

@Preview(name = "Voice rooms · Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "Voice rooms · Dark", widthDp = 393, heightDp = 780, showSystemUi = true,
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
        Scaffold(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            topBar = { MainTopBar(brandWeight = FontWeight.Medium) }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                VoiceRoomBody(
                    state = VoiceRoomUiState(
                        roomsState = UiRequestState.Success,
                        total = 2,
                        rooms = listOf(room, room.copy(id = "2", title = "Trò chuyện cuối ngày", isPrivate = true,
                            topicType = VoiceRoomTopicType.FREE_TALK, currentParticipants = 4))
                    )
                )
                BottomNavigationBar(currentRoute = AppDestinations.VOICE_ROOM.route, onSelect = {})
            }
        }
    }
}
