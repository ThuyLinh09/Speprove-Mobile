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
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.common.components.AppSearchField
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.common.components.FilterOption
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.screens.main.MainTopBar
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomFilter
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomUiState
import com.example.speprove.presentation.ui.theme.screenListPadding
import com.example.speprove.presentation.ui.theme.AppButtonShape
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.launch

@Composable
fun VoiceRoomBody(
    state: VoiceRoomUiState,
    modifier: Modifier = Modifier,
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
    val rooms = state.rooms
    val refreshing = rooms.isLoading
    val filtered = rooms.search.isNotBlank() || rooms.filter != VoiceRoomFilter()
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val topicOptions = listOf(FilterOption<VoiceRoomTopicType?>(null, stringResource(R.string.voice_room_all_topics))) +
        VoiceRoomTopicType.entries.map { FilterOption<VoiceRoomTopicType?>(it, stringResource(it.labelRes())) }
    val levelOptions = listOf(FilterOption<VoiceRoomLevel?>(null, stringResource(R.string.voice_room_all_levels))) +
        VoiceRoomLevel.entries.filter { it != VoiceRoomLevel.ALL }
            .map { FilterOption<VoiceRoomLevel?>(it, stringResource(it.labelRes())) }

    Box(modifier.fillMaxSize().background(colors.background).imePadding()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = screenListPadding(bottom = MainTabBottomPadding),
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
                        shape = AppButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.voice_room_create), modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
            item(key = "filters") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AppSearchField(
                            query = rooms.search,
                            onQueryChange = {
                                resetResultsScroll()
                                onSearch(it)
                            },
                            placeholder = stringResource(R.string.voice_room_search)
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RoomFilterChip(
                                options = topicOptions,
                                selected = rooms.filter.topicType,
                                label = rooms.filter.topicType?.let { stringResource(it.labelRes()) }
                                    ?: stringResource(R.string.voice_room_topic_label),
                                onSelected = {
                                    resetResultsScroll()
                                    onTopicTypeChange(it)
                                }
                            )
                            RoomFilterChip(
                                options = levelOptions,
                                selected = rooms.filter.level,
                                label = rooms.filter.level?.let { stringResource(it.labelRes()) }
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
                    if (rooms.requestState == UiRequestState.Success) {
                        Text(
                            text = stringResource(R.string.voice_room_count, rooms.total),
                            style = typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onRefresh, enabled = !refreshing && !rooms.isLoadingMore) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                }
            }
            if (rooms.items.isEmpty() && (refreshing || rooms.requestState == UiRequestState.Idle)) {
                items(4, key = { "skeleton-$it" }) { SkeletonCard(height = 156.dp, showLeading = true) }
            }
            val error = rooms.error
            if (error != null) {
                item(key = "error") {
                    ListStateMessage(
                        message = stringResource(ErrorMessageProvider.get(error)),
                        actionLabel = stringResource(R.string.retry),
                        onAction = onRefresh,
                        isError = true
                    )
                }
            }
            if (rooms.requestState == UiRequestState.Success && rooms.items.isEmpty() &&
                !rooms.hasNext && !rooms.isLoadingMore
            ) {
                item(key = "empty") {
                    ListStateMessage(
                        message = stringResource(if (filtered) R.string.voice_room_empty_filter else R.string.voice_room_empty),
                        actionLabel = if (filtered) stringResource(R.string.voice_room_clear_filters) else null,
                        onAction = onClearFilters
                    )
                }
            }
            items(rooms.items, key = { "room-${it.id}" }) { room ->
                VoiceRoomCard(room, enabled = !state.isBusy, onClick = { onJoinRoom(room) })
            }
            if (rooms.requestState == UiRequestState.Success) {
                loadMoreFooter(
                    hasNext = rooms.hasNext,
                    isLoading = rooms.isLoadingMore,
                    error = rooms.loadMoreError,
                    onLoadMore = onLoadMore,
                    key = "pagination",
                    autoLoad = true
                )
            }
        }
        val joiningFromList = state.joinState == UiRequestState.Loading &&
            !state.showCreateDialog && !state.showExistingRoomDialog && state.pinRoom == null
        if ((refreshing && rooms.items.isNotEmpty()) || joiningFromList) {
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

@Preview(name = "Voice rooms · Light", widthDp = 393, heightDp = 780, showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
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
            topBar = { MainTopBar() }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                VoiceRoomBody(
                    state = VoiceRoomUiState(
                        rooms = PagedListState(
                            filter = VoiceRoomFilter(),
                            hasLoaded = true,
                            total = 2,
                            items = listOf(
                                room,
                                room.copy(id = "2", title = "Trò chuyện cuối ngày", isPrivate = true,
                                    topicType = VoiceRoomTopicType.FREE_TALK, currentParticipants = 4)
                            )
                        )
                    )
                )
                BottomNavigationBar(currentRoute = AppDestinations.VOICE_ROOM.route, onSelect = {})
            }
        }
    }
}
