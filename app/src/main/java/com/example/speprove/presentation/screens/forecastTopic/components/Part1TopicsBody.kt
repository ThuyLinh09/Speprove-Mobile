package com.example.speprove.presentation.screens.forecastTopic.components

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Topic
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AutoLoadMoreFooter
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.screens.forecastTopic.ForecastTopicsUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun Part1TopicsBody(
    state: ForecastTopicsUiState,
    onTopicClick: (id: String) -> Unit,
    onClearSearch: () -> Unit = {},
    onRetry: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.forecastId, state.search) { listState.scrollToItem(0) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.forecastTopics.isNullOrEmpty() &&
            (state.forecastTopicState == UiRequestState.Loading || state.forecastTopicState == UiRequestState.Idle)
        ) {
            items(5, key = { "skeleton-$it" }) { SkeletonCard(height = 88.dp, showLeading = false) }
        }
        val error = state.forecastTopicState as? UiRequestState.Error
        if (error != null) {
            item(key = "error") {
                ListStateMessage(
                    message = stringResource(ErrorMessageProvider.get(error.exception)),
                    actionLabel = stringResource(R.string.retry),
                    onAction = onRetry,
                    isError = true
                )
            }
        }
        if (state.forecastTopicState == UiRequestState.Success && state.forecastTopics.isNullOrEmpty()) {
            item(key = "empty") {
                ListStateMessage(
                    message = stringResource(if (state.search.isBlank()) R.string.forecast_topic_empty else R.string.forecast_topic_search_empty),
                    actionLabel = if (state.search.isNotEmpty()) stringResource(R.string.clear_search) else null,
                    onAction = onClearSearch
                )
            }
        }
        items(state.forecastTopics.orEmpty(), key = { "topic-${it.id}" }) { topic ->
            Part1TopicItem(
                forecastTopic = topic,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { onTopicClick(topic.id) }
            )
        }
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

@Preview(name = "Topics · Light", widthDp = 393, heightDp = 700)
@Preview(name = "Topics · Dark", widthDp = 393, heightDp = 700,
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun Part1TopicsBodyPreview() {
    SpeproveTheme {
        Part1TopicsBody(
            state = ForecastTopicsUiState(
                forecastTopicState = UiRequestState.Success,
                forecastTopics = listOf(ForecastTopic("1", 1, Topic("1", "Work & Study", "work-study")))
            ),
            onTopicClick = {}
        )
    }
}
