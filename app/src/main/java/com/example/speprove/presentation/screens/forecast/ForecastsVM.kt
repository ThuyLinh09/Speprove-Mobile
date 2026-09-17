package com.example.speprove.presentation.screens.forecast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForecastsVM @Inject constructor(
    private val forecastUseCase: ForecastUseCase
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
                    forecastState = UiRequestState.Loading
                )
            }

            try {
                val forecasts = forecastUseCase.getListForecast()
                _uiState.update {
                    it.copy(
                        forecasts = forecasts,
                        forecastState = UiRequestState.Success
                    )
                }
            }
            catch (e: AppException){
                _uiState.update {
                    it.copy(
                        forecastState = UiRequestState.Error(e)
                    )
                }
            }
        }
    }
}