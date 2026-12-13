package com.example.speprove.presentation.screens.forecastTopic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.presentation.screens.forecastTopic.components.ForecastTopicsBody

@Composable
fun ForecastTopicsScreen(
    forecastId: String,
    forecastName: String?,
    forecastTopicsVM: ForecastTopicsVM = hiltViewModel(),
    onBackClick: () -> Unit,
    onPart1TopicClick: (ForecastTopic) -> Unit,
    onPart2CategoryClick: (category: String) -> Unit
) {
    LaunchedEffect(forecastId) { forecastTopicsVM.getListForecastTopic(forecastId) }

    val overviewState by forecastTopicsVM.overviewState.collectAsStateWithLifecycle()
    val allPart1State by forecastTopicsVM.uiState.collectAsStateWithLifecycle()

    ForecastTopicsBody(
        forecastId = forecastId,
        forecastName = forecastName,
        overviewState = overviewState,
        allPart1State = allPart1State,
        onBackClick = onBackClick,
        onPart1TopicClick = onPart1TopicClick,
        onPart2CategoryClick = onPart2CategoryClick,
        onSearch = forecastTopicsVM::search,
        onRetry = forecastTopicsVM::refresh,
        onLoadMore = forecastTopicsVM::loadMore
    )
}
