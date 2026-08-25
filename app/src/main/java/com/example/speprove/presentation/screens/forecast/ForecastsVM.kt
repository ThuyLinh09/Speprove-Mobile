package com.example.speprove.presentation.screens.forecast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.forecast.ForecastsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForecastsVM @Inject constructor(
    private val forecastsUseCase: ForecastsUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(ForecastsUiState())
    val uiState: StateFlow<ForecastsUiState> = _uiState.asStateFlow()

    init {
        getListForecast()
    }
    fun getListForecast(){
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null
                )
            }

            try {
                val forecasts = forecastsUseCase()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        forecasts = forecasts,
                        isGetListForecastSuccess = true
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