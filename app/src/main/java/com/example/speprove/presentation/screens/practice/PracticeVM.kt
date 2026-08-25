package com.example.speprove.presentation.screens.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.domain.useCases.forecast.QuestionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PracticeVM @Inject constructor(
    private val questionsUseCase: QuestionsUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(PracticeUiState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    fun selectQuestion(question: Question) {
        _uiState.update {
            it.copy(
                selectedQuestion = question
            )
        }
    }
    fun getListQuestion(topicId: String){
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isQuestionLoading = true
                )
            }

            try {
                val questions = questionsUseCase(topicId)
                _uiState.update {
                    it.copy(
                        isQuestionLoading = false,
                        isGetListQuestionSuccess = true,
                        questions = questions
                    )
                }
            }
            catch (e: AppException){
                _uiState.update {
                    it.copy(
                        isQuestionLoading = false

                    )
                }
            }
        }
    }
}