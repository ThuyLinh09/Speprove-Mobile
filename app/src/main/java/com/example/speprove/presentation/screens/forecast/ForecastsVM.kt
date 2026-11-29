package com.example.speprove.presentation.screens.forecast

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForecastsVM @Inject constructor(
    private val forecastUseCase: ForecastUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(ForecastsUiState())
    val uiState: StateFlow<ForecastsUiState> = _uiState.asStateFlow()

    init {
        getListForecast()
    }

    fun getListForecast() {
        if (_uiState.value.forecastState == UiRequestState.Loading) return
        _uiState.update { it.copy(forecastState = UiRequestState.Loading) }

        viewModelScope.launch {
            try {
                val forecasts = forecastUseCase.getListForecast()
                ensureActive()
                _uiState.update {
                    it.copy(
                        forecasts = forecasts,
                        forecastState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                if (e !is AppException) Log.e("ForecastsVM", "Failed to load forecasts", e)
                _uiState.update {
                    it.copy(
                        forecastState = UiRequestState.Error(e as? AppException ?: AppException.Unknow)
                    )
                }
            }
        }
    }
}
