package com.example.speprove.presentation.screens.forecastTopic.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Topic
import com.example.speprove.presentation.screens.forecast.ForecastsUiState
import com.example.speprove.presentation.screens.forecast.components.ForecastsBody
import com.example.speprove.presentation.screens.forecastTopic.ForecastTopicsUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun ForecastTopicsBody(
    state: ForecastTopicsUiState,
    onForecastTopicClick: (id: String) -> Unit
){
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        items(state.forecastTopics ?: emptyList()){
            ForecastTopicItem(
                forecastTopic = it,
                modifier = Modifier
                    .clickable{
                        onForecastTopicClick(it.topic.id)
                    }
            )
        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun ForecastTopicsBodyPreview(){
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
//        ForecastTopicsBody(
//            state = ForecastTopicsUiState(forecastTopics = fakeForecastTopics)
//        )
    }
}