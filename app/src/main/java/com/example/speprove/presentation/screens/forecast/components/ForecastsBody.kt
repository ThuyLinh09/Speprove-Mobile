package com.example.speprove.presentation.screens.forecast.components

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AutoLoadMoreFooter
import com.example.speprove.presentation.common.components.SearchFilterBar
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.screens.forecast.ForecastsUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun ForecastsBody(
    state: ForecastsUiState,
    onForecastClick: (id: String) -> Unit,
    onSearch: (String) -> Unit = {},
    onRetry: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    val gridState = rememberLazyGridState()
    var previousSearch by rememberSaveable { mutableStateOf(state.search) }
    LaunchedEffect(state.search) {
        if (previousSearch != state.search) {
            gridState.scrollToItem(0)
            previousSearch = state.search
        }
    }
    Column(Modifier.fillMaxSize()) {
        SearchFilterBar(
            query = state.search,
            onQueryChange = onSearch,
            options = emptyList(),
            selectedFilter = Unit,
            onFilterChange = {},
            placeholder = stringResource(R.string.forecast_search),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            state = gridState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 90.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.forecasts.isEmpty() &&
                (state.forecastState == UiRequestState.Loading || state.forecastState == UiRequestState.Idle)
            ) {
                items(6, key = { "skeleton-$it" }) {
                    SkeletonCard(height = 280.dp, showLeading = false)
                }
            }
            val error = state.forecastState as? UiRequestState.Error
            if (error != null) {
                item(key = "error", span = { GridItemSpan(maxLineSpan) }) {
                    ListStateMessage(
                        message = stringResource(ErrorMessageProvider.get(error.exception)),
                        actionLabel = stringResource(R.string.retry),
                        onAction = onRetry,
                        isError = true
                    )
                }
            }
            if (state.forecastState == UiRequestState.Success && state.forecasts.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    ListStateMessage(
                        message = stringResource(if (state.search.isBlank()) R.string.forecast_empty else R.string.forecast_search_empty),
                        actionLabel = if (state.search.isNotEmpty()) stringResource(R.string.clear_search) else null,
                        onAction = { onSearch("") }
                    )
                }
            }
            items(state.forecasts, key = { "forecast-${it.id}" }) { forecast ->
                ForecastItem(
                    forecast = forecast,
                    modifier = Modifier.clip(RoundedCornerShape(13.dp)).clickable { onForecastClick(forecast.id) }
                )
            }
            if (state.forecastState == UiRequestState.Success &&
                (state.hasNext || state.loadingMore || state.loadMoreError != null)
            ) {
                item(key = "pagination", span = { GridItemSpan(maxLineSpan) }) {
                    AutoLoadMoreFooter(
                        hasNext = state.hasNext,
                        isLoading = state.loadingMore,
                        errorMessage = state.loadMoreError?.let { stringResource(ErrorMessageProvider.get(it)) },
                        onLoadMore = onLoadMore
                    )
                }
            }
        }
    }
}

@Preview(name = "Forecasts · Light", widthDp = 393, heightDp = 852)
@Preview(name = "Forecasts · Dark", widthDp = 393, heightDp = 852,
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Forecasts · Narrow", widthDp = 320, heightDp = 700, fontScale = 1.2f)
@Composable
private fun ForecastsBodyPreview() {
    SpeproveTheme {
        ForecastsBody(
            state = ForecastsUiState(
                forecastState = UiRequestState.Success,
                forecasts = listOf(Forecast("1", "Forecast quý 3 năm 2026", null), Forecast("2", "Forecast quý 2 năm 2026", null))
            ),
            onForecastClick = {}
        )
    }
}
