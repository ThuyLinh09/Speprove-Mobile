package com.example.speprove.presentation.screens.forecast

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.components.AppError
import com.example.speprove.presentation.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.forecast.components.ForecastsBody

@Composable
fun ForecastsScreen(
    forecastsVM: ForecastsVM = hiltViewModel(),
    onForecastClick: (id: String) -> Unit
){
    val uiState by forecastsVM.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ){
            ForecastsBody(
                state = uiState,
                onForecastClick = onForecastClick
            )
            when (val state = uiState.forecastState) {

                is UiRequestState.Loading -> {
                    AppLoadingOverlay()
                }

                is UiRequestState.Error -> {
                    AppError(
                        message = stringResource(
                            ErrorMessageProvider.get(state.exception)
                        ),
                        onRetry = {
                            forecastsVM.getListForecast()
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