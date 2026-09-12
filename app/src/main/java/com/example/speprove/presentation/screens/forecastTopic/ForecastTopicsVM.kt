package com.example.speprove.presentation.screens.forecastTopic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.forecast.ForecastTopicsUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForecastTopicsVM @Inject constructor(
    private val forecastTopicsUseCase: ForecastTopicsUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(ForecastTopicsUiState())
    val uiState: StateFlow<ForecastTopicsUiState> = _uiState.asStateFlow()

    fun getListForecastTopic(forecastId: String){
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    forecastTopicState = UiRequestState.Loading
                )
            }

            try {
                val forecastTopics = forecastTopicsUseCase(forecastId)
                _uiState.update {
                    it.copy(
                        forecastTopics = forecastTopics,
                        forecastTopicState = UiRequestState.Success
                    )
                }
            }
            catch (e: AppException){
                _uiState.update {
                    it.copy(
                        forecastTopicState = UiRequestState.Error(e)
                    )
                }
            }
        }
    }
}