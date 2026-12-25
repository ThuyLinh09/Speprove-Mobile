package com.example.speprove.presentation.screens.voiceRoom.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.TabHero
import com.example.speprove.presentation.common.components.cardBorder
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
import com.example.speprove.presentation.common.components.DropdownFilterChip
import com.example.speprove.presentation.common.components.FilterOption
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomFilter
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomUiState
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.launch

private const val FILTERS_INDEX = 1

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
    onJoinByLink: () -> Unit = {},
    onJoinRoom: (VoiceRoom) -> Unit = {}
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    val sides = Modifier.padding(horizontal = ScreenHorizontalPadding)
    fun resetResultsScroll() {
        if (listState.firstVisibleItemIndex > FILTERS_INDEX) {
            scope.launch { listState.scrollToItem(FILTERS_INDEX, -statusBar) }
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
            contentPadding = PaddingValues(bottom = MainTabBottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "title") {
                TabHero(
                    stringResource(R.string.voice_room_title),
                    stringResource(R.string.voice_room_subtitle)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.weight(1f)) {
                            AppButton(stringResource(R.string.voice_room_create), onCreateRoom, enabled = !state.isBusy)
                        }
                        OutlinedButton(
                            onClick = onJoinByLink,
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                            enabled = !state.isBusy,
                            border = cardBorder(),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surfaceBright),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text(stringResource(R.string.voice_room_join_by_link), style = typography.labelLarge)
                        }
                    }
                }
            }
            item(key = "filters") {
                    Column(sides, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppSearchField(
                            query = rooms.search,
                            onQueryChange = {
                                resetResultsScroll()
                                onSearch(it)
                            },
                            placeholder = stringResource(R.string.voice_room_search)
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DropdownFilterChip(
                                options = topicOptions,
                                active = rooms.filter.topicType != null,
                                label = rooms.filter.topicType?.let { stringResource(it.labelRes()) }
                                    ?: stringResource(R.string.voice_room_topic_label),
                                onSelected = {
                                    resetResultsScroll()
                                    onTopicTypeChange(it)
                                }
                            )
                            DropdownFilterChip(
                                options = levelOptions,
                                active = rooms.filter.level != null,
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
                        modifier = sides,
                        style = typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            item(key = "results") {
                Row(
                    modifier = sides.fillMaxWidth(),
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
                items(4, key = { "skeleton-$it" }) { SkeletonCard(sides, height = 156.dp) }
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
                VoiceRoomCard(room, sides, enabled = !state.isBusy, onClick = { onJoinRoom(room) })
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
            !state.showCreateDialog && !state.showExistingRoomDialog && !state.showInviteDialog
        if ((refreshing && rooms.items.isNotEmpty()) || joiningFromList) {
            LinearProgressIndicator(Modifier.align(Alignment.TopCenter).statusBarsPadding().fillMaxWidth())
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
