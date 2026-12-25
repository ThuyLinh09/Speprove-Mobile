package com.example.speprove.presentation.screens.forecastTopic.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Part2Category
import com.example.speprove.domain.models.forecast.Topic
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppSearchField
import com.example.speprove.presentation.common.components.PillTabs
import com.example.speprove.presentation.common.components.TILES_PER_ROW
import com.example.speprove.presentation.common.components.TileRow
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.ui.theme.screenListPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme

private const val PART_1 = 0
private const val PART_2_3 = 1

@Composable
internal fun ForecastTopicsBody(
    forecastName: String?,
    state: PagedListState<ForecastTopic, String>,
    onBackClick: () -> Unit,
    onPart1TopicClick: (ForecastTopic) -> Unit,
    onPart2CategoryClick: (String) -> Unit,
    onSearch: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    initialTab: Int = PART_1
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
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
            ToolBarComponent(
                title = forecastName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.forecast_topics_title),
                onBackPress = onBackClick,
                subtitle = stringResource(R.string.forecast_topics_subtitle)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            state = listState,
            contentPadding = screenListPadding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "parts") {
                PillTabs(
                    listOf(stringResource(R.string.forecast_topics_part1), stringResource(R.string.forecast_topics_part23)),
                    selected = tab,
                    onSelect = { tab = it }
                )
            }
            if (tab == PART_2_3) {
                items(Part2Category.entries.chunked(TILES_PER_ROW), key = { "category-${it.first().value}" }) { row ->
                    TileRow(row) { category, modifier ->
                        TopicTile(category.label, category.icon, { onPart2CategoryClick(category.value) }, modifier)
                    }
                }
                return@LazyColumn
            }
            item(key = "search") {
                AppSearchField(
                    query = state.search,
                    onQueryChange = updateSearch,
                    placeholder = stringResource(R.string.forecast_topic_search)
                )
            }
            part1TopicItems(state, onPart1TopicClick, onRetry, onClearSearch = { updateSearch("") })
            if (state.requestState == UiRequestState.Success) {
                loadMoreFooter(
                    hasNext = state.hasNext,
                    isLoading = state.isLoadingMore,
                    error = state.loadMoreError,
                    onLoadMore = onLoadMore,
                    key = "pagination",
                    autoLoad = true
                )
            }
        }
    }
}

internal val Part2Category.icon: ImageVector
    get() = when (this) {
        Part2Category.OBJECT -> Icons.Rounded.Inventory2
        Part2Category.PERSON -> Icons.Rounded.Person
        Part2Category.EVENT -> Icons.Rounded.Event
        Part2Category.ACTIVITY -> Icons.Rounded.DirectionsRun
        Part2Category.PLACE -> Icons.Rounded.Place
        Part2Category.FAVOURITE -> Icons.Rounded.Star
    }

private val previewTopics = PagedListState(
    filter = "",
    hasLoaded = true,
    items = listOf(
        ForecastTopic("1", 1, Topic("1", "Hometown", "hometown")),
        ForecastTopic("2", 2, Topic("2", "Work or study", "work")),
        ForecastTopic("3", 3, Topic("3", "A subject you enjoy learning", "subject")),
        ForecastTopic("4", 4, Topic("4", "Daily routine", "daily-routine")),
        ForecastTopic("5", 5, Topic("5", "Public transport", "public-transport"))
    )
)

@Preview(name = "Part 1 - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "Part 1 - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun Part1TopicsPreview() {
    SpeproveTheme { ForecastTopicsBody("Forecast Q3 2026", previewTopics, {}, {}, {}, {}, {}, {}) }
}

@Preview(name = "Part 2 and 3 - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Composable
private fun Part2TopicsPreview() {
    SpeproveTheme { ForecastTopicsBody("Forecast Q3 2026", previewTopics, {}, {}, {}, {}, {}, {}, PART_2_3) }
}
