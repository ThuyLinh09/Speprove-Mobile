package com.example.speprove.presentation.screens.forecast.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.presentation.screens.forecast.ForecastsUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.SkeletonCard

@Composable
fun ForecastsBody(
    state: ForecastsUiState,
    onForecastClick: (id: String) -> Unit
){
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize(),

    ) {
        val screenWidth = maxWidth
        val minSize = 160.dp
        val columnCount = maxOf(
            1,
            (screenWidth / minSize)
                .toInt()
        )
        val spaceWidth = (maxWidth - minSize * columnCount)/3

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = minSize),
            modifier = Modifier.fillMaxSize().padding(horizontal = spaceWidth/2, vertical = spaceWidth),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalArrangement = Arrangement.spacedBy(spaceWidth)
        ) {

            if (state.forecasts.isEmpty() && state.forecastState == UiRequestState.Loading) {
                items(6) {
                    SkeletonCard(
                        modifier = Modifier.padding(horizontal = spaceWidth / 2),
                        height = 150.dp,
                        showLeading = false,
                    )
                }
            }

            items(state.forecasts ?: emptyList()){
                ForecastItem(
                    forecast = it,
                    modifier = Modifier
                        .padding(horizontal = spaceWidth/2)
                        .clip(RoundedCornerShape(13.dp))

                        .clickable{
                            onForecastClick(it.id)
                        }
                )
            }
        }
    }

}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun ForecastsBodyPreview(){
    SpeproveTheme() {
        val fakeForecasts = listOf(
            Forecast(
                id = "1",
                name = "Education",
                thumbnail = null
            ),
            Forecast(
                id = "2",
                name = "Technology",
                thumbnail = null
            ),
            Forecast(
                id = "3",
                name = "Environment",
                thumbnail = null
            ),
            Forecast(
                id = "4",
                name = "Health",
                thumbnail = null
            )
        )
        ForecastsBody(
            state = ForecastsUiState(forecasts = fakeForecasts)
        ) { }
    }
}
