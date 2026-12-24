package com.example.speprove.presentation.screens.forecast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.speprove.data.local.PracticeBookmark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.screens.forecast.components.ForecastsBody

@Composable
fun ForecastsScreen(
    forecastsVM: ForecastsVM = hiltViewModel(),
    onResumePractice: (PracticeBookmark) -> Unit,
    onForecastClick: (com.example.speprove.domain.models.forecast.Forecast) -> Unit
) {
    val uiState by forecastsVM.uiState.collectAsStateWithLifecycle()
    val sizes by forecastsVM.sizes.collectAsStateWithLifecycle()
    var bookmark by remember(forecastsVM) { mutableStateOf(forecastsVM.lastPractice()) }
    LifecycleResumeEffect(forecastsVM) {
        bookmark = forecastsVM.lastPractice()
        onPauseOrDispose { }
    }
    ForecastsBody(
        state = uiState,
        bookmark = bookmark,
        sizes = sizes,
        onForecastShown = forecastsVM::loadSize,
        onResumePractice = onResumePractice,
        onForecastClick = onForecastClick,
        onSearch = forecastsVM::search,
        onFilterChange = forecastsVM::setFilter,
        onRetry = forecastsVM::getListForecast,
        onLoadMore = forecastsVM::loadMore
    )
}
