package com.example.speprove.presentation.common.pagination

import android.util.Log
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.presentation.common.UiRequestState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PageRequest<F>(val page: Int, val limit: Int, val search: String, val filter: F)

data class PagedListState<T, F>(
    val items: List<T> = emptyList(),
    val search: String = "",
    val filter: F,
    val page: Int = 0,
    val total: Int = 0,
    val hasNext: Boolean = false,
    val hasLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: AppException? = null,
    val loadMoreError: AppException? = null
) {
    val requestState: UiRequestState
        get() = when {
            isLoading -> UiRequestState.Loading
            error != null -> UiRequestState.Error(error)
            hasLoaded -> UiRequestState.Success
            else -> UiRequestState.Idle
        }
}

class PagedListStateHolder<T, F>(
    private val scope: CoroutineScope,
    initialFilter: F,
    private val itemKey: (T) -> Any,
    private val loadPage: suspend (PageRequest<F>) -> Page<T>,
    private val pageSize: Int = 10,
    private val searchDebounceMillis: Long = 350L
) {
    init {
        require(pageSize > 0)
        require(searchDebounceMillis >= 0)
    }

    private val _state = MutableStateFlow(PagedListState<T, F>(filter = initialFilter))
    val state: StateFlow<PagedListState<T, F>> = _state.asStateFlow()
    private var requestJob: Job? = null

    fun search(value: String) {
        if (_state.value.search == value) return
        _state.value = PagedListState(search = value, filter = _state.value.filter)
        fetch(refresh = true, debounce = true)
    }

    fun setFilter(value: F, search: String = _state.value.search) {
        if (_state.value.filter == value && _state.value.search == search) return
        _state.value = PagedListState(search = search, filter = value)
        fetch(refresh = true)
    }

    fun refresh() = fetch(refresh = true)

    fun refreshLoadedPages() = fetch(refresh = true, preservePages = true)

    internal suspend fun refreshFirstPage() {
        while (requestJob?.isActive == true) requestJob?.join()
        fetch(refresh = true, keepTail = true)
        requestJob?.join()
    }

    fun updateItem(key: Any, transform: (T) -> T) = updateItems { item ->
        if (itemKey(item) == key) transform(item) else item
    }

    fun updateItems(transform: (T) -> T) {
        _state.update { state -> state.copy(items = state.items.map(transform)) }
    }

    fun loadMore() {
        val current = _state.value
        if (requestJob?.isActive == true || !current.hasLoaded || !current.hasNext || current.error != null) return
        fetch(refresh = false)
    }

    private fun fetch(
        refresh: Boolean,
        debounce: Boolean = false,
        preservePages: Boolean = false,
        keepTail: Boolean = false
    ) {
        requestJob?.cancel()
        val current = _state.value
        val request = PageRequest(
            page = if (refresh) 1 else current.page + 1,
            limit = pageSize,
            search = current.search.trim(),
            filter = current.filter
        )
        _state.update {
            it.copy(isLoading = refresh, isLoadingMore = !refresh, error = null, loadMoreError = null)
        }
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                if (debounce) delay(searchDebounceMillis)
                var result = loadPage(request)
                if (keepTail && current.hasLoaded) result = mergeFirstPage(current, result)
                if (preservePages) {
                    val items = result.items.toMutableList()
                    val lastPage = current.page.coerceAtLeast(1)
                    for (page in 2..lastPage) {
                        if (!result.pagination.hasNext) break
                        ensureActive()
                        result = loadPage(request.copy(page = page))
                        items.addAll(result.items)
                    }
                    result = result.copy(items = items)
                }
                ensureActive()
                _state.update {
                    it.copy(
                        items = (if (refresh) result.items else it.items + result.items).distinctBy(itemKey),
                        page = result.pagination.page,
                        total = result.pagination.total,
                        hasNext = result.pagination.hasNext,
                        hasLoaded = true,
                        isLoading = false,
                        isLoadingMore = false,
                        error = null,
                        loadMoreError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = e as? AppException ?: AppException.Unknow
                if (e !is AppException) {
                    Log.e("PagedListStateHolder", "Failed to load page ${request.page}", e)
                }
                _state.update {
                    if (refresh) it.copy(isLoading = false, error = error)
                    else it.copy(isLoadingMore = false, loadMoreError = error)
                }
            }
        }
        requestJob = job
        job.invokeOnCompletion {
            if (requestJob === job) {
                requestJob = null
                _state.update { it.copy(isLoading = false, isLoadingMore = false) }
            }
        }
        job.start()
    }

    private fun mergeFirstPage(current: PagedListState<T, F>, first: Page<T>): Page<T> {
        if (!first.pagination.hasNext || first.items.size != pageSize) return first
        val added = first.pagination.total - current.total
        if (added !in 0 until first.items.size) return first
        val overlap = first.items.size - added
        if (first.items.drop(added).map(itemKey) != current.items.take(overlap).map(itemKey)) return first

        val merged = first.items + current.items.drop(overlap)
        val hasNext = merged.size < first.pagination.total
        val page = if (hasNext) merged.size / pageSize else first.pagination.totalPages
        return Page(merged, first.pagination.copy(page = page, hasNext = hasNext, hasPrev = page > 1))
    }
}
