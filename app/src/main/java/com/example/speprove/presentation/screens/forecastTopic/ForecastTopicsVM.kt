package com.example.speprove.presentation.screens.forecastTopic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.forecast.ForecastTopicsUseCase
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
                    isLoading = true,
                    error = null
                )
            }

            try {
                val forecastTopics = forecastTopicsUseCase(forecastId)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        forecastTopics = forecastTopics,
                        isGetListForecastTopicsSuccess = true
                    )
                }
            }
            catch (e: AppException){
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e
                    )
                }
            }
        }
    }
}