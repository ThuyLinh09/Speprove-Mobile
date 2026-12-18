package com.example.speprove.presentation.screens.forecastTopic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForecastTopicsVM @Inject constructor(
    private val forecastUseCase: ForecastUseCase
) : ViewModel() {
    private val pager = PagedListStateHolder<ForecastTopic, String>(
        scope = viewModelScope,
        initialFilter = "",
        itemKey = { it.id },
        pageSize = 12,
        loadPage = { request ->
            forecastUseCase.getListForecastTopic(
                request.filter, request.page, request.limit, request.search
            )
        }
    )

    val uiState = pager.state
    private val _overviewState = MutableStateFlow(pager.state.value)
    val overviewState = _overviewState.asStateFlow()

    init {
        viewModelScope.launch {
            pager.state.collect { page ->
                if (page.search.isEmpty() &&
                    (_overviewState.value.requestState != UiRequestState.Success ||
                        page.requestState == UiRequestState.Success)
                ) {
                    _overviewState.value = page.copy(items = page.items.take(5))
                }
            }
        }
    }

    fun getListForecastTopic(forecastId: String) {
        if (forecastId.isNotBlank() && pager.state.value.filter != forecastId) {
            _overviewState.value = PagedListState(filter = forecastId)
            pager.setFilter(forecastId, search = "")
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
