package com.example.speprove.presentation.screens.forecastTopic

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForecastTopicsVM @Inject constructor(
    private val forecastUseCase: ForecastUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(ForecastTopicsUiState())
    val uiState: StateFlow<ForecastTopicsUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    fun getListForecastTopic(forecastId: String) {
        val currentState = _uiState.value
        if (currentState.forecastId == forecastId && currentState.forecastTopicState == UiRequestState.Loading) return

        loadJob?.cancel()
        if (forecastId.isBlank()) {
            _uiState.update {
                it.copy(
                    forecastId = forecastId,
                    forecastTopics = null,
                    forecastTopicState = UiRequestState.Error(AppException.BadRequest)
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                forecastId = forecastId,
                forecastTopics = if (it.forecastId == forecastId) it.forecastTopics else null,
                forecastTopicState = UiRequestState.Loading
            )
        }

        loadJob = viewModelScope.launch {
            try {
                val forecastTopics = forecastUseCase.getListForecastTopic(forecastId)
                ensureActive()
                _uiState.update {
                    it.copy(
                        forecastTopics = forecastTopics,
                        forecastTopicState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                if (e !is AppException) Log.e("ForecastTopicsVM", "Failed to load forecast topics", e)
                _uiState.update {
                    it.copy(
                        forecastTopicState = UiRequestState.Error(e as? AppException ?: AppException.Unknow)
                    )
                }
            }
        }
    }
}
