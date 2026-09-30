package com.example.speprove.presentation.screens.practiceHistory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.practice.AudioState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PracticeHistoryVM @Inject constructor(
    private val attemptUseCase: AttemptUseCase,
    private val mainAudioPlayer: AudioPlayer,
    private val wordAudioPlayer: AudioPlayer
    ): ViewModel() {
    private val _uiState = MutableStateFlow(PracticeHistoryUiState())
    val uiState: StateFlow<PracticeHistoryUiState> = _uiState.asStateFlow()
    init {
        viewModelScope.launch {
            mainAudioPlayer.state.collect { audioPlayerState ->
                _uiState.update {
                    it.copy(
                        audioPlayerState = audioPlayerState
                    )
                }
            }
        }
    }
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

    fun toggleRecordedAudio() {
        when (_uiState.value.audioState) {

            AudioState.PLAYING_RECORD -> {
                mainAudioPlayer.pause()

                _uiState.update {
                    it.copy(
                        audioState = AudioState.PAUSED_RECORD
                    )
                }
            }

            AudioState.PAUSED_RECORD -> {
                mainAudioPlayer.resume()

                _uiState.update {
                    it.copy(
                        audioState = AudioState.PLAYING_RECORD
                    )
                }
            }

            else -> {
                playAudio()
            }
        }
    }

    fun playAudio(){
        val audioUrl = _uiState.value.selectedAttempt?.audioUrl ?: return
        mainAudioPlayer.play(path = audioUrl)
        _uiState.update {
            it.copy(
                audioState = AudioState.PAUSED_RECORD
            )
        }
    }

    fun seekRecordedAudio(position: Int) {
        mainAudioPlayer.seekTo(position)
    }

    override fun onCleared() {
        mainAudioPlayer.release()
        super.onCleared()
    }

    fun getWordAudio(id: String, wordIndex: Int){
        viewModelScope.launch {

            try {
                val wordAudioResponse = attemptUseCase.getWordAudio(id, wordIndex, "6a39327951e4e740bc28e90f")
                _uiState.update {
                    it.copy(
                        expectedAudioUrl = wordAudioResponse.audioUrl
                    )
                }
            }
            catch (e: AppException){

            }
        }
    }

    fun playExpectedAudio(){
        mainAudioPlayer.pause()

        _uiState.update {
            it.copy(
                audioState = AudioState.PAUSED_RECORD
            )
        }
        val url = _uiState.value.expectedAudioUrl ?: return

        wordAudioPlayer.play(path = url)
    }

    fun playSpokenAudio(
        startTime: Double,
        endTime: Double
    ) {
        mainAudioPlayer.pause()

        _uiState.update {
            it.copy(
                audioState = AudioState.PAUSED_RECORD
            )
        }
        val audioUrl = _uiState.value.selectedAttempt?.audioUrl ?: return

        wordAudioPlayer.playSegment(
            path = audioUrl,
            startTime = startTime,
            endTime = endTime
        )
    }
}