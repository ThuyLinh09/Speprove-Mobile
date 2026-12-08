package com.example.speprove.presentation.screens.forecast

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.screens.forecast.components.ForecastsBody

@Composable
fun ForecastsScreen(
    forecastsVM: ForecastsVM = hiltViewModel(),
    onForecastClick: (id: String) -> Unit
) {
    val uiState by forecastsVM.uiState.collectAsStateWithLifecycle()
    Scaffold { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            ForecastsBody(
                state = uiState,
                onForecastClick = onForecastClick,
                onSearch = forecastsVM::search,
                onRetry = forecastsVM::getListForecast,
                onLoadMore = forecastsVM::loadMore
            )
        }
    }
}
