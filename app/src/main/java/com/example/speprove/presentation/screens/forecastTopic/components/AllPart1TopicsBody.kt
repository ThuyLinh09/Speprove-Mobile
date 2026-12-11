package com.example.speprove.presentation.screens.forecastTopic.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AutoLoadMoreFooter
import com.example.speprove.presentation.common.components.SearchFilterBar
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.screens.forecastTopic.ForecastTopicsUiState

@Composable
internal fun AllPart1TopicsBody(
    state: ForecastTopicsUiState,
    onBackClick: () -> Unit,
    onTopicClick: (ForecastTopic) -> Unit,
    onSearch: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit
) {
    val listState = rememberLazyListState()
    val updateSearch: (String) -> Unit = { query ->
        if (query != state.search) {
            listState.requestScrollToItem(0)
            onSearch(query)
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ToolBarComponent(showBackButton = true, title = stringResource(R.string.forecast_topics_part1), onBackPress = onBackClick)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            state = listState,
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "search") {
                SearchFilterBar(query = state.search, onQueryChange = updateSearch, options = emptyList(),
                    selectedFilter = Unit, onFilterChange = {},
                    placeholder = stringResource(R.string.forecast_topic_search), modifier = Modifier.fillMaxWidth())
            }
            part1TopicItems(state, onTopicClick, onRetry, onClearSearch = { updateSearch("") })
            if (state.forecastTopicState == UiRequestState.Success &&
                (state.hasNext || state.loadingMore || state.loadMoreError != null)
            ) {
                item(key = "pagination") {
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
