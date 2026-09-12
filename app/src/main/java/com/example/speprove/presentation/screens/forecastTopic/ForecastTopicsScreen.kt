package com.example.speprove.presentation.screens.forecastTopic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.components.AppError
import com.example.speprove.presentation.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.forecastTopic.components.ForecastTopicsBody
import com.example.speprove.presentation.screens.forecastTopic.components.PartTabSelector

@Composable
fun ForecastTopicsScreen(
    forecastId: String,
    forecastTopicsVM: ForecastTopicsVM = hiltViewModel(),
    onForecastTopicClick: (id: String) -> Unit
){
    LaunchedEffect(forecastId) {
        forecastTopicsVM.getListForecastTopic(forecastId)
    }
    val uiState by forecastTopicsVM.uiState.collectAsStateWithLifecycle()
    var selectedPart by rememberSaveable {
        mutableIntStateOf(1)
    }
    Scaffold(
        modifier = Modifier.fillMaxSize()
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
                        ForecastTopicsBody(
                            state = uiState,
                            onForecastTopicClick = onForecastTopicClick
                        )
                    }

                    2 -> {
                        ForecastTopicsBody(
                            state = uiState,
                            onForecastTopicClick = {}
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