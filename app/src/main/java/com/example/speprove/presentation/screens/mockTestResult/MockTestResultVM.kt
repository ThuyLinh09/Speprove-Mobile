package com.example.speprove.presentation.screens.mockTestResult

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.practice.AudioState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import javax.inject.Inject

@HiltViewModel
class MockTestResultVM @Inject constructor(
    private val mockTestUseCase: MockTestUseCase,
    private val attemptUseCase: AttemptUseCase,
    private val mainAudioPlayer: AudioPlayer,
    private val wordAudioPlayer: AudioPlayer

    ) : ViewModel() {
    private val _uiState = MutableStateFlow(MockTestResultUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            mainAudioPlayer.state.collect { audioPlayerState ->
                _uiState.update { state ->
                    state.copy(
                        audioPlayerState = audioPlayerState,
                        audioState = if (audioPlayerState.isPlaying) AudioState.PLAYING_RECORD else state.audioState
                    )
                }
            }
        }
    }

    fun load(sessionId: String) {
        if (sessionId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(resultState = UiRequestState.Loading) }
            try {
                val session = mockTestUseCase.getSpeakingSession(sessionId)
                _uiState.update {
                    it.copy(
                        resultState = UiRequestState.Success,
                        session = session
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(resultState = UiRequestState.Error(error as? AppException ?: AppException.Unknow))
                }
            }
        }
    }

    fun expandItem(resultId: String) {
        stopAllAudio()
        val isCollapsing = _uiState.value.expandedId == resultId
        _uiState.update {
            it.copy(
                expandedId = if (isCollapsing) null else resultId,
                attemptDetailState = if (isCollapsing) UiRequestState.Idle else it.attemptDetailState
            )
        }
        if (!isCollapsing) getAttemptDetail(resultId)
    }

    fun getAttemptDetail(id: String){
        if (_uiState.value.selectedAttempt?.id == id) return
        viewModelScope.launch {
            _uiState.update { it.copy(attemptDetailState = UiRequestState.Loading) }

            try {
                val attempt = attemptUseCase.getAttemptDetail(id)
                _uiState.update {
                    it.copy(
                        selectedAttempt = attempt,
                        attemptDetailState = UiRequestState.Success
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(attemptDetailState = UiRequestState.Error(error as? AppException ?: AppException.Unknow))
                }
            }
        }
    }
    fun toggleRecordedAudio() {
        val playerState = mainAudioPlayer.state.value
        when {
            playerState.isPlaying -> {
                mainAudioPlayer.pause()
                _uiState.update { it.copy(audioState = AudioState.PAUSED_RECORD) }
            }
            playerState.url == _uiState.value.selectedAttempt?.audioUrl && playerState.duration > 0 -> {
                mainAudioPlayer.resume()
                _uiState.update { it.copy(audioState = AudioState.PLAYING_RECORD) }
            }
            else -> playAudio()
        }
    }
    fun playAudio(){
        val audioUrl = _uiState.value.selectedAttempt?.audioUrl ?: return
        wordAudioPlayer.stop()
        mainAudioPlayer.play(path = audioUrl)
        _uiState.update { it.copy(audioState = AudioState.PLAYING_RECORD) }
    }
    fun seekRecordedAudio(position: Int) {
        mainAudioPlayer.seekTo(position)
    }
    fun playExpectedAudio(){
        mainAudioPlayer.pause()
        wordAudioPlayer.stop()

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
        wordAudioPlayer.stop()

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

    fun getWordAudio(id: String, wordIndex: Int){
        viewModelScope.launch {
            _uiState.update { it.copy(expectedAudioUrl = null) }
            try {
                val wordAudioResponse = attemptUseCase.getWordAudio(id, wordIndex, "6a39327951e4e740bc28e90f")
                _uiState.update {
                    it.copy(
                        expectedAudioUrl = wordAudioResponse.audioUrl
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
            }
        }
    }

    fun stopWordAudio() = wordAudioPlayer.stop()

    fun stopAllAudio() {
        mainAudioPlayer.stop()
        wordAudioPlayer.stop()
        _uiState.update { it.copy(audioState = AudioState.IDLE) }
    }

    override fun onCleared() {
        mainAudioPlayer.release()
        wordAudioPlayer.release()
        super.onCleared()
    }
}
