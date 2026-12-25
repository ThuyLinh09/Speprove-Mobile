package com.example.speprove.presentation.screens.forecastTopic.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.components.TILES_PER_ROW
import com.example.speprove.presentation.common.components.TileRow
import com.example.speprove.presentation.common.pagination.PagedListState

internal fun LazyListScope.part1TopicItems(
    state: PagedListState<ForecastTopic, String>,
    onTopicClick: (ForecastTopic) -> Unit,
    onRetry: () -> Unit,
    onClearSearch: (() -> Unit)? = null
) {
    if (state.items.isEmpty() &&
        (state.isLoading || state.requestState == UiRequestState.Idle)
    ) {
        items(4, key = { "skeleton-$it" }) {
            TileRow(listOf(0, 1)) { _, modifier -> SkeletonCard(modifier, height = 124.dp, showLeading = false) }
        }
    }
    val error = state.error
    if (error != null) {
        item(key = "error") {
            ListStateMessage(
                message = stringResource(ErrorMessageProvider.get(error)),
                actionLabel = stringResource(R.string.retry),
                onAction = onRetry,
                isError = true
            )
        }
    }
    if (state.requestState == UiRequestState.Success && state.items.isEmpty()) {
        item(key = "empty") {
            ListStateMessage(
                message = stringResource(if (state.search.isBlank()) R.string.forecast_topic_empty else R.string.forecast_topic_search_empty),
                actionLabel = if (onClearSearch != null && state.search.isNotEmpty()) {
                    stringResource(R.string.clear_search)
                } else null,
                onAction = { onClearSearch?.invoke() }
            )
        }
    }
    items(state.items.chunked(TILES_PER_ROW), key = { "topic-${it.first().id}" }) { row ->
        TileRow(row) { topic, modifier ->
            TopicTile(topic.topic.name, rememberTopicIcon(topic.topic.name), { onTopicClick(topic) }, modifier)
        }
    }
}
