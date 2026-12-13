package com.example.speprove.presentation.screens.forecastTopic.components

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Topic
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.screens.forecastTopic.ForecastTopicsUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
internal fun ForecastTopicsBody(
    forecastId: String,
    forecastName: String?,
    overviewState: ForecastTopicsUiState,
    allPart1State: ForecastTopicsUiState,
    onBackClick: () -> Unit,
    onPart1TopicClick: (ForecastTopic) -> Unit,
    onPart2CategoryClick: (String) -> Unit,
    onSearch: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit
) {
    var showAllPart1 by rememberSaveable(forecastId) { mutableStateOf(false) }
    val closePart1 = { showAllPart1 = false }
    BackHandler(enabled = showAllPart1, onBack = closePart1)

    if (showAllPart1) {
        AllPart1TopicsBody(
            state = allPart1State,
            onBackClick = closePart1,
            onTopicClick = onPart1TopicClick,
            onSearch = onSearch,
            onRetry = onRetry,
            onLoadMore = onLoadMore
        )
    } else {
        ForecastTopicsOverview(
            state = overviewState,
            forecastName = forecastName,
            onBackClick = onBackClick,
            onPart1TopicClick = onPart1TopicClick,
            onPart2CategoryClick = onPart2CategoryClick,
            onViewAll = {
                onSearch("")
                showAllPart1 = true
            },
            onRetry = onRetry
        )
    }
}

@Composable
private fun ForecastTopicsOverview(
    state: ForecastTopicsUiState,
    forecastName: String?,
    onBackClick: () -> Unit,
    onPart1TopicClick: (ForecastTopic) -> Unit,
    onPart2CategoryClick: (String) -> Unit,
    onViewAll: () -> Unit,
    onRetry: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ToolBarComponent(
                showBackButton = true,
                title = forecastName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.forecast_topics_title),
                onBackPress = onBackClick
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "part1-heading") {
                Text(stringResource(R.string.forecast_topics_part1), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp))
            }
            part1TopicItems(
                state = state,
                onTopicClick = onPart1TopicClick,
                onRetry = onRetry
            )
            if (state.forecastTopicState == UiRequestState.Success && state.forecastTopics.isNotEmpty()) {
                item(key = "part1-view-all") {
                    TextButton(onClick = onViewAll, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.forecast_topics_view_all))
                    }
                }
            }
            item(key = "part23-heading") {
                Text(stringResource(R.string.forecast_topics_part23), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp))
            }
            item(key = "part23-categories") {
                Part2CategoryItems(onCategoryClick = onPart2CategoryClick)
            }
        }
    }
}

private val previewTopics = ForecastTopicsUiState(
    forecastTopicState = UiRequestState.Success,
    forecastTopics = listOf(
        ForecastTopic("1", 1, Topic("1", "Hometown", "hometown")),
        ForecastTopic("2", 2, Topic("2", "Work or study", "work")),
        ForecastTopic("3", 3, Topic("3", "A subject you enjoy learning", "subject")),
        ForecastTopic("4", 4, Topic("4", "Daily routine", "daily-routine")),
        ForecastTopic("5", 5, Topic("5", "Public transport", "public-transport"))
    )
)

@Preview(name = "Overview - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "Overview - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ForecastTopicsOverviewPreview() {
    SpeproveTheme {
        ForecastTopicsOverview(
            state = previewTopics,
            forecastName = "Forecast Q3 2026",
            onBackClick = {},
            onPart1TopicClick = {},
            onPart2CategoryClick = {},
            onViewAll = {},
            onRetry = {}
        )
    }
}

@Preview(name = "All Part 1 - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "All Part 1 - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AllPart1TopicsPreview() {
    SpeproveTheme { AllPart1TopicsBody(previewTopics, {}, {}, {}, {}, {}) }
}
