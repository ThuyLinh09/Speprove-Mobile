package com.example.speprove.presentation.screens.practiceHistory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PracticeHistoryVM @Inject constructor(
    private val attemptUseCase: AttemptUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(PracticeHistoryUiState())
    val uiState: StateFlow<PracticeHistoryUiState> = _uiState.asStateFlow()

    fun getListAttempt(forecastQuestionId: String){
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    practiceHistoryState = UiRequestState.Loading
                )
            }

            try {
                val attempts = attemptUseCase.getListAttempt(forecastQuestionId)
                _uiState.update {
                    it.copy(
                        attempts = attempts,
                        practiceHistoryState = UiRequestState.Success
                    )
                }
            }
            catch (e: AppException){
                _uiState.update {
                    it.copy(
                        practiceHistoryState = UiRequestState.Error(e)
                    )
                }
            }
        }
    }

    fun expandItem(resultId: String) {
        _uiState.update { state ->
            state.copy(
                expandedId =
                    if (state.expandedId == resultId) {
                        null
                    } else {
                        resultId
                    }
            )
        }
        getAttemptDetail(resultId)
    }

    fun getAttemptDetail(id: String){
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    practiceHistoryState = UiRequestState.Loading
                )
            }

            try {
                val attempt = attemptUseCase.getAttemptDetail(id)
                _uiState.update {
                    it.copy(
                        selectedAttempt = attempt,
                        practiceHistoryState = UiRequestState.Success
                    )
                }
            }
            catch (e: AppException){
                _uiState.update {
                    it.copy(
                        practiceHistoryState = UiRequestState.Error(e)
                    )
                }
            }
        }
    }
}