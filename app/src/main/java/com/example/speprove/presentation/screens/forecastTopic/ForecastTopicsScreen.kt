package com.example.speprove.presentation.screens.forecastTopic

import androidx.compose.foundation.layout.Box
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.domain.models.forecast.Part2Category
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppError
import com.example.speprove.presentation.common.components.AppLoadingOverlay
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
){
    LaunchedEffect(forecastId) {
        forecastTopicsVM.getListForecastTopic(forecastId)
    }
    val uiState by forecastTopicsVM.uiState.collectAsStateWithLifecycle()
    var selectedPart by rememberSaveable {
        mutableIntStateOf(1)
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            ToolBarComponent(
                showBackButton = true,
                title = "Forecast Topic",
                onBackPress = onBackClick,
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ){
            Column(
                modifier = Modifier
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ){
                PartTabSelector(
                    selectedPart = selectedPart,
                    onPartSelected = { selectedPart = it }
                )
                when (selectedPart) {
                    1 -> {
                        Part1TopicsBody(
                            state = uiState,
                            onTopicClick = onPart1TopicClick
                        )
                    }

                    2 -> {
                        Part2CategoriesBody(
                            onCategoryClick = onPart2CategoryClick
                        )
                    }
                }
            }
            when (val state = uiState.forecastTopicState) {

                is UiRequestState.Loading -> {
                    AppLoadingOverlay()
                }

                is UiRequestState.Error -> {
                    AppError(
                        message = stringResource(
                            ErrorMessageProvider.get(state.exception)
                        ),
                        onRetry = {
                            forecastTopicsVM.getListForecastTopic(forecastId)
                        }
                    )
                }

                is UiRequestState.Success -> {

                }

                is UiRequestState.Idle -> {

                }
            }
        }

    }
}
