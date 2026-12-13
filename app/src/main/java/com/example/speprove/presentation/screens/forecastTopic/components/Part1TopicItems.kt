package com.example.speprove.presentation.screens.forecastTopic.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.screens.forecastTopic.ForecastTopicsUiState

fun LazyListScope.part1TopicItems(
    state: ForecastTopicsUiState,
    onTopicClick: (ForecastTopic) -> Unit,
    onRetry: () -> Unit,
    onClearSearch: (() -> Unit)? = null
) {
    if (state.forecastTopics.isEmpty() &&
        (state.forecastTopicState == UiRequestState.Loading || state.forecastTopicState == UiRequestState.Idle)
    ) {
        items(5, key = { "skeleton-$it" }) { SkeletonCard(height = 52.dp, showLeading = false) }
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
    if (state.forecastTopicState == UiRequestState.Success && state.forecastTopics.isEmpty()) {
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
    items(state.forecastTopics, key = { "topic-${it.id}" }) { topic ->
        TopicChoiceCard(
            text = topic.topic.name,
            onClick = { onTopicClick(topic) },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2
        )
    }
}
