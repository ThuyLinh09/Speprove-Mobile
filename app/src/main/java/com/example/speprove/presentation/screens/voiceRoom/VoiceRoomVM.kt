package com.example.speprove.presentation.screens.voiceRoom

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomRealtimeEvent
import com.example.speprove.domain.models.voiceRoom.VoiceRoomStatus
import com.example.speprove.domain.params.voiceRoom.CreateVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.JoinVoiceRoomParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType
import com.example.speprove.domain.params.voiceRoom.GetVoiceRoomsParams
import com.example.speprove.domain.useCases.VoiceRoomUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.navigation.VoiceRoomNavigationState
import com.example.speprove.presentation.common.pagination.PageResult
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VoiceRoomVM @Inject constructor(
    private val voiceRoomUseCase: VoiceRoomUseCase,
    private val accountUseCase: AccountUseCase,
    private val navigationState: VoiceRoomNavigationState
) : ViewModel() {
    private var realtimeJob: Job? = null
    private var realtimeRefreshJob: Job? = null
    private var realtimeDirty = false
    private var screenActive = false
    private var participantCountVersion = 0L
    private val participantCounts = mutableMapOf<String, Pair<Long, Int>>()
    private var actionJob: Job? = null
    private var pendingRoomId: String? = null
    private var refreshOnResume = false
    private var currentUserId: String? = null
    private val _uiState = MutableStateFlow(VoiceRoomUiState())
    val uiState = _uiState.asStateFlow()
    private val pager = PagedListStateHolder<VoiceRoom, VoiceRoomFilter>(
        scope = viewModelScope,
        initialFilter = VoiceRoomFilter(),
        itemKey = { it.id },
        pageSize = 12,
        loadPage = { request ->
            val requestVersion = participantCountVersion
            val result = voiceRoomUseCase.getActiveRooms(
                GetVoiceRoomsParams(
                    page = request.page,
                    limit = request.limit,
                    search = request.search,
                    topicType = request.filter.topicType,
                    level = request.filter.level
                )
            )
            val rooms = result.items.map { room ->
                val update = participantCounts[room.id]
                if (update != null && update.first > requestVersion) room.copy(currentParticipants = update.second)
                else {
                    participantCounts.remove(room.id)
                    room
                }
            }
            PageResult(rooms, result.pagination.page, result.pagination.total, result.pagination.hasNext)
        }
    )

    init {
        viewModelScope.launch {
            pager.state.collect { page ->
                _uiState.update {
                    it.copy(
                        rooms = page.items.map { room ->
                            participantCounts[room.id]?.let { room.copy(currentParticipants = it.second) } ?: room
                        },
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
                if (!page.isLoading && !page.isLoadingMore) {
                    participantCounts.keys.retainAll(page.items.map { it.id }.toSet())
                    if (realtimeDirty) scheduleRealtimeRefresh()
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

    fun refresh() {
        participantCounts.clear()
        pager.refresh()
        if (_uiState.value.realtimeState is UiRequestState.Error) startRealtime(restart = true)
    }

    fun loadMore() = pager.loadMore()

    fun openCreateDialog() {
        if (actionInProgress()) return
        _uiState.update {
            it.copy(showCreateDialog = true, createdRoom = null, createState = UiRequestState.Idle,
                joinState = UiRequestState.Idle, joinErrorRes = null)
        }
    }

    fun dismissCreateDialog() {
        if (actionInProgress()) return
        val hadCreatedRoom = _uiState.value.createdRoom != null
        _uiState.update {
            it.copy(showCreateDialog = false, createdRoom = null, createState = UiRequestState.Idle,
                joinState = UiRequestState.Idle, joinErrorRes = null)
        }
        if (hadCreatedRoom) pager.refresh()
    }

    fun createAndJoin(params: CreateVoiceRoomParams) {
        if (actionInProgress() || !_uiState.value.showCreateDialog) return
        val existingRoom = _uiState.value.createdRoom
        if (existingRoom == null && (params.title.trim().isEmpty() || params.title.trim().length > 100 ||
                params.maxParticipants !in 2..10 || (params.isPrivate && !validPin(params.pinCode)))
        ) {
            _uiState.update { it.copy(createState = UiRequestState.Error(AppException.Validation)) }
            return
        }
        _uiState.update {
            it.copy(createState = if (existingRoom == null) UiRequestState.Loading else UiRequestState.Success,
                joinState = UiRequestState.Idle, joinErrorRes = null)
        }
        actionJob = viewModelScope.launch {
            var created = existingRoom
            try {
                if (created == null) {
                    created = voiceRoomUseCase.createRoom(
                        params.copy(title = params.title.trim(), pinCode = params.pinCode.takeIf { params.isPrivate })
                    )
                    ensureActive()
                    currentUserId = created.host.id
                    _uiState.update { it.copy(createdRoom = created, createState = UiRequestState.Success) }
                    pager.refresh()
                }
                // The creator is the host and can join their private room without a PIN.
                performJoin(created, null)
            } catch (error: CancellationException) {
                resetActionLoading()
                throw error
            } catch (error: Exception) {
                ensureActive()
                if (created == null) {
                    _uiState.update { it.copy(createState = UiRequestState.Error(appError(error))) }
                } else {
                    handleJoinFailure(created, null, error)
                }
            }
        }
    }

    fun selectRoom(room: VoiceRoom) {
        if (actionInProgress() || _uiState.value.showCreateDialog || _uiState.value.pinRoom != null) return
        if (room.status != VoiceRoomStatus.ACTIVE || room.currentParticipants >= room.maxParticipants) {
            _uiState.update { it.copy(messageRes = if (room.status == VoiceRoomStatus.ACTIVE)
                R.string.voice_room_full else R.string.voice_room_closed) }
            pager.refresh()
            return
        }
        _uiState.update { it.copy(joinState = UiRequestState.Loading, joiningRoomId = room.id, joinErrorRes = null) }
        actionJob = viewModelScope.launch {
            try {
                val latest = voiceRoomUseCase.getRoom(room.id)
                ensureActive()
                if (latest.currentParticipants >= latest.maxParticipants) {
                    _uiState.update { it.copy(joinState = UiRequestState.Idle, joiningRoomId = null,
                        messageRes = R.string.voice_room_full) }
                    pager.refresh()
                    return@launch
                }
                if (latest.isPrivate) {
                    val userId = currentUserId ?: accountUseCase.getProfile().id.also { currentUserId = it }
                    ensureActive()
                    if (latest.host.id != userId) {
                        _uiState.update { it.copy(pinRoom = latest, joinState = UiRequestState.Idle, joiningRoomId = null) }
                        return@launch
                    }
                }
                performJoin(latest, null)
            } catch (error: CancellationException) {
                resetActionLoading()
                throw error
            } catch (error: Exception) {
                ensureActive()
                handleJoinFailure(room, null, error)
            }
        }
    }

    fun submitPin(pinCode: String) {
        val room = _uiState.value.pinRoom ?: return
        if (actionInProgress()) return
        if (!validPin(pinCode)) {
            _uiState.update { it.copy(joinState = UiRequestState.Error(AppException.Validation),
                joinErrorRes = R.string.voice_room_pin_format_error) }
            return
        }
        _uiState.update { it.copy(joinState = UiRequestState.Loading, joiningRoomId = room.id, joinErrorRes = null) }
        actionJob = viewModelScope.launch {
            try {
                performJoin(room, pinCode)
            } catch (error: CancellationException) {
                resetActionLoading()
                throw error
            } catch (error: Exception) {
                ensureActive()
                handleJoinFailure(room, pinCode, error)
            }
        }
    }

    fun dismissPinDialog() {
        if (actionInProgress()) return
        _uiState.update { it.copy(pinRoom = null, joinState = UiRequestState.Idle, joinErrorRes = null) }
    }

    private suspend fun performJoin(room: VoiceRoom, pinCode: String?) {
        _uiState.update { it.copy(joinState = UiRequestState.Loading, joiningRoomId = room.id, joinErrorRes = null) }
        val connection = voiceRoomUseCase.joinRoom(room.id, JoinVoiceRoomParams(pinCode))
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        if (connection.room.id != room.id) throw AppException.InvalidServerResponse
        navigationState.saveConnection(connection)
        pendingRoomId = room.id
        _uiState.update {
            it.copy(joinedRoomId = room.id, joiningRoomId = null,
                joinState = UiRequestState.Success, joinErrorRes = null,
                showCreateDialog = false, createdRoom = null, pinRoom = null, createState = UiRequestState.Idle)
        }
    }

    private suspend fun handleJoinFailure(room: VoiceRoom, pinCode: String?, error: Exception) {
        val exception = appError(error)
        var message = ErrorMessageProvider.get(exception)
        var latest: VoiceRoom? = null
        if (exception == AppException.NotFound || exception == AppException.ResourceGone) {
            message = R.string.voice_room_closed
        } else if (exception == AppException.Forbidden) {
            try {
                latest = voiceRoomUseCase.getRoom(room.id)
                message = when {
                    latest.currentParticipants >= latest.maxParticipants -> R.string.voice_room_full
                    latest.isPrivate && pinCode != null -> R.string.voice_room_pin_incorrect
                    else -> ErrorMessageProvider.get(exception)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (refreshError: Exception) {
                if (refreshError == AppException.NotFound || refreshError == AppException.ResourceGone) {
                    message = R.string.voice_room_closed
                }
            }
        }
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        _uiState.update {
            // A room may have become private after it was displayed in the list.
            if (latest?.isPrivate == true && pinCode == null && latest.host.id != currentUserId &&
                message != R.string.voice_room_full && !it.showCreateDialog
            ) {
                it.copy(pinRoom = latest, joiningRoomId = null, joinState = UiRequestState.Idle, joinErrorRes = null)
            } else {
                val inlineError = it.showCreateDialog || it.pinRoom != null
                it.copy(joiningRoomId = null, joinState = UiRequestState.Error(exception),
                    joinErrorRes = message,
                    messageRes = if (inlineError) null else message,
                    createdRoom = if (message == R.string.voice_room_closed) null else it.createdRoom)
            }
        }
        pager.refresh()
    }

    fun onRoomNavigationHandled(roomId: String) {
        if (_uiState.value.joinedRoomId == roomId) {
            _uiState.update { it.copy(joinedRoomId = null, joinState = UiRequestState.Idle) }
            refreshOnResume = true
        }
    }

    fun onResume() {
        screenActive = true
        startRealtime()
        navigationState.takeExitMessage()?.let { message ->
            _uiState.update { it.copy(messageRes = message) }
        }
        if (refreshOnResume) {
            refreshOnResume = false
            pager.refresh()
        }
    }

    fun onScreenStopped() {
        screenActive = false
        realtimeJob?.cancel()
        realtimeJob = null
        realtimeRefreshJob?.cancel()
        realtimeRefreshJob = null
        realtimeDirty = false
        participantCounts.clear()
        _uiState.update { it.copy(realtimeState = UiRequestState.Idle) }
    }

    private fun startRealtime(restart: Boolean = false) {
        if (!screenActive) return
        if (restart) {
            realtimeJob?.cancel()
            realtimeJob = null
        }
        if (realtimeJob?.isActive == true) return
        realtimeJob = viewModelScope.launch {
            voiceRoomUseCase.observeLobby().collect { event ->
                when (event) {
                    VoiceRoomRealtimeEvent.Connecting -> _uiState.update { it.copy(realtimeState = if (it.realtimeState is UiRequestState.Error) it.realtimeState else UiRequestState.Loading) }
                    VoiceRoomRealtimeEvent.Connected -> {
                        _uiState.update { it.copy(realtimeState = UiRequestState.Success) }
                        participantCounts.clear()
                        realtimeDirty = true
                        scheduleRealtimeRefresh()
                    }
                    is VoiceRoomRealtimeEvent.Disconnected ->
                        _uiState.update { it.copy(realtimeState = UiRequestState.Error(event.error)) }
                    is VoiceRoomRealtimeEvent.ParticipantCountChanged -> {
                        val page = pager.state.value
                        if (page.isLoading || page.isLoadingMore || page.items.any { it.id == event.roomId }) {
                            participantCounts[event.roomId] = ++participantCountVersion to event.count
                            pager.updateItem(event.roomId) { it.copy(currentParticipants = event.count) }
                        }
                    }
                    is VoiceRoomRealtimeEvent.RoomChanged -> {
                        participantCounts.remove(event.roomId)
                        realtimeDirty = true
                        scheduleRealtimeRefresh()
                    }
                    is VoiceRoomRealtimeEvent.RoomClosed -> {
                        participantCounts.remove(event.roomId)
                        realtimeDirty = true
                        scheduleRealtimeRefresh()
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun scheduleRealtimeRefresh() {
        if (!screenActive || realtimeRefreshJob?.isActive == true) return
        realtimeRefreshJob = viewModelScope.launch {
            delay(350)
            val page = pager.state.value
            if (screenActive && realtimeDirty && !page.isLoading && !page.isLoadingMore) {
                realtimeDirty = false
                pager.refreshLoadedPages()
            }
        }
    }

    override fun onCleared() {
        onScreenStopped()
        navigationState.clearPendingConnection(pendingRoomId)
        super.onCleared()
    }

    fun clearMessage() = _uiState.update { it.copy(messageRes = null) }

    private fun actionInProgress(): Boolean = actionJob?.isActive == true || _uiState.value.isBusy

    private fun validPin(value: String?): Boolean = value?.let { it.length == 6 && it.all { digit -> digit in '0'..'9' } } == true

    private fun appError(error: Exception): AppException {
        if (error !is AppException) Log.e("VoiceRoomVM", "Voice room request failed", error)
        return error as? AppException ?: AppException.Unknow
    }

    private fun resetActionLoading() {
        _uiState.update {
            it.copy(createState = if (it.createState == UiRequestState.Loading) UiRequestState.Idle else it.createState,
                joinState = if (it.joinState == UiRequestState.Loading) UiRequestState.Idle else it.joinState,
                joiningRoomId = null)
        }
    }
}
