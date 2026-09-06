package com.example.speprove.presentation.screens.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.domain.useCases.forecast.AudioUrlUseCase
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
    private val questionsUseCase: QuestionsUseCase,
    private val audioUrlUseCase: AudioUrlUseCase,
    private val audioPlayer: AudioPlayer
): ViewModel() {
    private val _uiState = MutableStateFlow(PracticeUiState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    fun selectQuestion(question: Question) {
        _uiState.update {
            it.copy(
                selectedQuestion = question
            )
        }
        getAudioUrl(question.id, "6a39327951e4e740bc28e90f")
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

    fun getAudioUrl(questionId: String, voiceId: String){
        viewModelScope.launch {
            try{
                val audioUrlResponse = audioUrlUseCase(questionId, voiceId)
                _uiState.update {
                    it.copy(
                        audioUrl = audioUrlResponse.audioUrl,
                        isQuestionVisible = false
                    )
                }
                playQuestion()
            }
            catch (e: AppException){

            }
        }

    }
    fun toggleQuestionVisibility() {
        _uiState.update {
            it.copy(
                isQuestionVisible = !it.isQuestionVisible
            )
        }
    }
    fun playQuestion(){
        val audioUrl = _uiState.value.audioUrl ?: return
        audioPlayer.play(
            url = audioUrl,
            onStarted = {
                _uiState.update {
                    it.copy(isPlaying = true)
                }
            },
            onCompleted = {
                _uiState.update {
                    it.copy(isPlaying = false)
                }
            },

            onError = {
                _uiState.update {
                    it.copy(isPlaying = false)
                }
            }
        )
    }

    fun stopAudio(){
        audioPlayer.stop()

        _uiState.update {
            it.copy(isPlaying = false)
        }
    }

    override fun onCleared() {
        audioPlayer.release()
        super.onCleared()
    }
}