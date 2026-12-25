package com.example.speprove.presentation.screens.forecast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.local.PracticeProgressStore
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastFilter
import com.example.speprove.domain.models.forecast.ForecastSize
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

    private val _sizes = MutableStateFlow(emptyMap<String, ForecastSize>())
    val sizes = _sizes.asStateFlow()
    private val requestedSizes = mutableSetOf<String>()

    init {
        pager.refresh()
    }

    fun loadSize(forecastId: String) {
        if (!requestedSizes.add(forecastId)) return
        viewModelScope.launch {
            try {
                val size = forecastUseCase.getForecastSize(forecastId)
                _sizes.update { it + (forecastId to size) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                requestedSizes.remove(forecastId)
            }
        }
    }

    fun lastPractice() = progress.read()

    fun search(value: String) = pager.search(value)

    fun setFilter(filter: ForecastFilter) = pager.setFilter(filter)

    fun getListForecast() = pager.refresh()

    fun loadMore() = pager.loadMore()
}
