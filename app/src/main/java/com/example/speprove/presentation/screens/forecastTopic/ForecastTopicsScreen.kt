package com.example.speprove.presentation.screens.forecastTopic

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.presentation.common.components.SearchFilterBar
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.screens.forecastTopic.components.Part1TopicsBody
import com.example.speprove.presentation.screens.forecastTopic.components.Part2CategoriesBody
import com.example.speprove.presentation.screens.forecastTopic.components.PartTabSelector

@Composable
fun ForecastTopicsScreen(
    forecastId: String,
    forecastTopicsVM: ForecastTopicsVM = hiltViewModel(),
    onBackClick: () -> Unit,
    onPart1TopicClick: (id: String) -> Unit,
    onPart2CategoryClick: (category: String) -> Unit
) {
    LaunchedEffect(forecastId) { forecastTopicsVM.getListForecastTopic(forecastId) }
    val uiState by forecastTopicsVM.uiState.collectAsStateWithLifecycle()
    var selectedPart by rememberSaveable(forecastId) { mutableIntStateOf(1) }
    Scaffold(
        topBar = {
            ToolBarComponent(showBackButton = true, title = "Forecast Topic", onBackPress = onBackClick)
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PartTabSelector(selectedPart = selectedPart, onPartSelected = { selectedPart = it })
            when (selectedPart) {
                1 -> {
                    SearchFilterBar(
                        query = uiState.search,
                        onQueryChange = forecastTopicsVM::search,
                        options = emptyList(),
                        selectedFilter = Unit,
                        onFilterChange = {},
                        placeholder = stringResource(R.string.forecast_topic_search),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    Part1TopicsBody(
                        state = uiState,
                        onTopicClick = onPart1TopicClick,
                        onClearSearch = { forecastTopicsVM.search("") },
                        onRetry = forecastTopicsVM::refresh,
                        onLoadMore = forecastTopicsVM::loadMore
                    )
                }
                2 -> Part2CategoriesBody(onCategoryClick = onPart2CategoryClick)
            }
        }
    }
}
