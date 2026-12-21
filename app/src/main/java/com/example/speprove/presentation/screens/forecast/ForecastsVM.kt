package com.example.speprove.presentation.screens.forecast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.local.PracticeProgressStore
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastFilter
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ForecastsVM @Inject constructor(
    private val forecastUseCase: ForecastUseCase,
    private val progress: PracticeProgressStore
) : ViewModel() {
    private val pager = PagedListStateHolder<Forecast, ForecastFilter>(
        scope = viewModelScope,
        initialFilter = ForecastFilter(),
        itemKey = { it.id },
        pageSize = 12,
        loadPage = { request ->
            forecastUseCase.getListForecast(request.page, request.limit, request.search, request.filter)
        }
    )

    val uiState = pager.state

    init {
        pager.refresh()
    }

    fun lastPractice() = progress.read()

    fun search(value: String) = pager.search(value)

    fun setFilter(filter: ForecastFilter) = pager.setFilter(filter)

    fun getListForecast() = pager.refresh()

    fun loadMore() = pager.loadMore()
}
