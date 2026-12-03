package com.example.speprove.presentation.screens.voiceRoom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType
import com.example.speprove.domain.params.voiceRoom.GetVoiceRoomsParams
import com.example.speprove.domain.useCases.VoiceRoomUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.pagination.PageResult
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VoiceRoomVM @Inject constructor(private val voiceRoomUseCase: VoiceRoomUseCase) : ViewModel() {
    private val _uiState = MutableStateFlow(VoiceRoomUiState())
    val uiState = _uiState.asStateFlow()
    private val pager = PagedListStateHolder<VoiceRoom, VoiceRoomFilter>(
        scope = viewModelScope,
        initialFilter = VoiceRoomFilter(),
        itemKey = { it.id },
        pageSize = 12,
        loadPage = { request ->
            val result = voiceRoomUseCase.getActiveRooms(
                GetVoiceRoomsParams(
                    page = request.page,
                    limit = request.limit,
                    search = request.search,
                    topicType = request.filter.topicType,
                    level = request.filter.level
                )
            )
            PageResult(result.items, result.pagination.page, result.pagination.total, result.pagination.hasNext)
        }
    )

    init {
        viewModelScope.launch {
            pager.state.collect { page ->
                _uiState.update {
                    it.copy(
                        rooms = page.items,
                        search = page.search,
                        filter = page.filter,
                        total = page.total,
                        hasNext = page.hasNext,
                        loadingMore = page.isLoadingMore,
                        loadMoreError = page.loadMoreError,
                        roomsState = when {
                            page.isLoading -> UiRequestState.Loading
                            page.error != null -> UiRequestState.Error(page.error)
                            page.hasLoaded -> UiRequestState.Success
                            else -> UiRequestState.Idle
                        }
                    )
                }
            }
        }
        pager.refresh()
    }

    fun search(value: String) = pager.search(value)

    fun setTopicType(value: VoiceRoomTopicType?) =
        pager.setFilter(pager.state.value.filter.copy(topicType = value))

    fun setLevel(value: VoiceRoomLevel?) =
        pager.setFilter(pager.state.value.filter.copy(level = value))

    fun clearFilters() {
        pager.search("")
        pager.setFilter(VoiceRoomFilter())
    }

    fun refresh() = pager.refresh()

    fun loadMore() = pager.loadMore()
}
