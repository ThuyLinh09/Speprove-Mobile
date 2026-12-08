package com.example.speprove.presentation.screens.forecastTopic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.useCases.ForecastUseCase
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
class ForecastTopicsVM @Inject constructor(
    private val forecastUseCase: ForecastUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(ForecastTopicsUiState())
    val uiState = _uiState.asStateFlow()
    private val pager = PagedListStateHolder<ForecastTopic, String>(
        scope = viewModelScope,
        initialFilter = "",
        itemKey = { it.id },
        pageSize = 12,
        loadPage = { request ->
            val result = forecastUseCase.getListForecastTopic(
                request.filter, request.page, request.limit, request.search
            )
            PageResult(result.items, result.pagination.page, result.pagination.total, result.pagination.hasNext)
        }
    )

    init {
        viewModelScope.launch {
            pager.state.collect { page ->
                _uiState.update {
                    it.copy(
                        forecastId = page.filter,
                        forecastTopics = page.items,
                        search = page.search,
                        hasNext = page.hasNext,
                        loadingMore = page.isLoadingMore,
                        loadMoreError = page.loadMoreError,
                        forecastTopicState = when {
                            page.isLoading -> UiRequestState.Loading
                            page.error != null -> UiRequestState.Error(page.error)
                            page.hasLoaded -> UiRequestState.Success
                            else -> UiRequestState.Idle
                        }
                    )
                }
            }
        }
    }

    fun getListForecastTopic(forecastId: String) {
        if (forecastId.isNotBlank() && pager.state.value.filter != forecastId) {
            pager.setFilter(forecastId)
        }
    }

    fun search(value: String) {
        if (pager.state.value.filter.isNotBlank()) pager.search(value)
    }

    fun refresh() {
        if (pager.state.value.filter.isNotBlank()) pager.refresh()
    }

    fun loadMore() = pager.loadMore()
}
