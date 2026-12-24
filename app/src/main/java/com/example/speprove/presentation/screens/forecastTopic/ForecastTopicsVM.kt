package com.example.speprove.presentation.screens.forecastTopic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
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

    fun getListForecastTopic(forecastId: String) {
        if (forecastId.isNotBlank() && pager.state.value.filter != forecastId) {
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
