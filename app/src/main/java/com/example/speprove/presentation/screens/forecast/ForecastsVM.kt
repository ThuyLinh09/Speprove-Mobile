package com.example.speprove.presentation.screens.forecast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.local.PracticeProgressStore
import com.example.speprove.domain.models.forecast.Forecast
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
class ForecastsVM @Inject constructor(
    private val forecastUseCase: ForecastUseCase,
    private val progress: PracticeProgressStore
) : ViewModel() {
    private val _uiState = MutableStateFlow(ForecastsUiState())
    val uiState = _uiState.asStateFlow()
    fun lastPractice() = progress.read()
    private val pager = PagedListStateHolder<Forecast, Unit>(
        scope = viewModelScope,
        initialFilter = Unit,
        itemKey = { it.id },
        pageSize = 12,
        loadPage = { request ->
            val result = forecastUseCase.getListForecast(request.page, request.limit, request.search)
            PageResult(result.items, result.pagination.page, result.pagination.total, result.pagination.hasNext)
        }
    )

    init {
        viewModelScope.launch {
            pager.state.collect { page ->
                _uiState.update {
                    it.copy(
                        forecasts = page.items,
                        search = page.search,
                        hasNext = page.hasNext,
                        loadingMore = page.isLoadingMore,
                        loadMoreError = page.loadMoreError,
                        forecastState = when {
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

    fun getListForecast() = pager.refresh()

    fun loadMore() = pager.loadMore()
}
