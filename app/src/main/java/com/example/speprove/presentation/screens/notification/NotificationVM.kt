package com.example.speprove.presentation.screens.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.notification.AppNotification
import com.example.speprove.domain.useCases.NotificationUseCase
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch

internal data class NotificationReadState(
    val pendingIds: Set<String> = emptySet(),
    val markingAll: Boolean = false,
    val failed: Boolean = false
)

@HiltViewModel
class NotificationVM @Inject constructor(
    private val notifications: NotificationUseCase
) : ViewModel() {
    private val _unreadCount = MutableStateFlow(0)
    val unreadCount = _unreadCount.asStateFlow()
    private var countJob: Job? = null
    private val pager = PagedListStateHolder<AppNotification, Boolean>(
        scope = viewModelScope,
        initialFilter = false,
        itemKey = { it.id },
        loadPage = { request ->
            val pendingCount = countJob
            val result = notifications.getNotifications(request.page, request.limit, unreadOnly = request.filter)
            currentCoroutineContext().ensureActive()
            if (request.page == 1 && pendingCount === countJob && (request.filter || !result.pagination.hasNext)) {
                pendingCount?.cancel()
                _unreadCount.value = if (request.filter) result.pagination.total else result.items.count { it.unread }
            }
            result
        }
    )
    val list = pager.state
    private val _readState = MutableStateFlow(NotificationReadState())
    internal val readState = _readState.asStateFlow()
    private val changes = notifications.updates().shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000))

    internal fun observe(inboxVisible: Boolean) = viewModelScope.launch {
        changes.onSubscription { emit(Unit) }.conflate().collect {
            refreshCount()
            if (inboxVisible) pager.refreshFirstPage() else countJob?.join()
        }
    }

    private fun refreshCount() {
        countJob?.cancel()
        countJob = viewModelScope.launch {
            repeat(2) { attempt ->
                try {
                    val count = notifications.getUnreadCount()
                    ensureActive()
                    _unreadCount.value = count
                    return@launch
                } catch (error: AppException) {
                    if (attempt > 0) return@launch
                    val seconds = when (error) {
                        is AppException.TooManyRequests -> error.retryAfterSeconds ?: 30
                        AppException.NetworkUnavailable, AppException.ServiceTimeout,
                        AppException.InternalServer, AppException.ExternalService,
                        AppException.MaintenanceMode -> 3
                        else -> return@launch
                    }
                    delay(seconds * 1_000L)
                }
            }
        }
    }

    fun refresh() {
        refreshCount()
        pager.refresh()
    }

    fun filter(unreadOnly: Boolean) = pager.setFilter(unreadOnly)

    fun loadMore() = pager.loadMore()

    fun clearError() {
        _readState.value = _readState.value.copy(failed = false)
    }

    private suspend fun read(id: String, wasUnread: Boolean): AppNotification {
        val updated = notifications.markRead(id)
        if (updated.id != id || updated.unread) throw AppException.InvalidServerResponse
        pager.updateItem(id) { updated }
        if (wasUnread) _unreadCount.value = (_unreadCount.value - 1).coerceAtLeast(0)
        refreshCount()
        if (list.value.filter || list.value.isLoading) pager.refreshLoadedPages()
        return updated
    }

    suspend fun openPush(id: String): AppNotification? = try {
        read(id, list.value.items.any { it.id == id && it.unread })
    } catch (_: AppException) {
        null
    }

    fun markRead(item: AppNotification) {
        val state = _readState.value
        if (!item.unread || state.markingAll || item.id in state.pendingIds) return
        _readState.value = state.copy(pendingIds = state.pendingIds + item.id)
        viewModelScope.launch {
            try {
                read(item.id, wasUnread = true)
            } catch (_: AppException) {
                _readState.value = _readState.value.copy(failed = true)
            } finally {
                val current = _readState.value
                _readState.value = current.copy(pendingIds = current.pendingIds - item.id)
            }
        }
    }

    fun markAllRead() {
        val state = _readState.value
        if (state.markingAll || state.pendingIds.isNotEmpty()) return
        val visibleIds = list.value.items.mapTo(mutableSetOf()) { it.id }
        _readState.value = state.copy(markingAll = true)
        viewModelScope.launch {
            try {
                notifications.markAllRead()
                pager.updateItems { if (it.unread && it.id in visibleIds) it.copy(unread = false) else it }
                _unreadCount.value = list.value.items.count { it.unread }
                refreshCount()
                pager.refreshLoadedPages()
            } catch (_: AppException) {
                _readState.value = _readState.value.copy(failed = true)
            } finally {
                _readState.value = _readState.value.copy(markingAll = false)
            }
        }
    }
}
