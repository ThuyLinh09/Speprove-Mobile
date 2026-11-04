package com.example.speprove.presentation.screens.forecastTopic.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Topic
import com.example.speprove.presentation.screens.forecastTopic.ForecastTopicsUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.SkeletonCard

@Composable
fun Part1TopicsBody(
    state: ForecastTopicsUiState,
    onTopicClick: (id: String) -> Unit
){
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        if (state.forecastTopics.isNullOrEmpty() && state.forecastTopicState == UiRequestState.Loading) {
            items(5) {
                SkeletonCard(height = 88.dp, showLeading = false)
            }
        }

        items(state.forecastTopics ?: emptyList()){
            Part1TopicItem(
                forecastTopic = it,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable{
                        onTopicClick(it.id)
                    }
            )
        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun Part1TopicsBodyPreview(){
    SpeproveTheme() {
        val fakeTopic = Topic(
            id = "1",
            name = "Name of Topic",
            slug = ""
        )
        val fakeForecastTopics = listOf(
            ForecastTopic(
                id = "1",
                order = 1,
                topic = fakeTopic
            ),
            ForecastTopic(
                id = "2",
                order = 1,
                topic = fakeTopic
            ),
            ForecastTopic(
                id = "3",
                order = 1,
                topic = fakeTopic
            ),
            ForecastTopic(
                id = "4",
                order = 1,
                topic = fakeTopic
            )
        )
        Part1TopicsBody(
            state = ForecastTopicsUiState(forecastTopics = fakeForecastTopics),
            onTopicClick = {}
        )
    }
}
