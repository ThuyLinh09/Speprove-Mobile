package com.example.speprove.presentation.screens.practiceHistory

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.practice.AudioState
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
class PracticeHistoryVM @Inject constructor(
    private val attemptUseCase: AttemptUseCase,
    private val mainAudioPlayer: AudioPlayer,
    private val wordAudioPlayer: AudioPlayer
    ): ViewModel() {
    private val _uiState = MutableStateFlow(PracticeHistoryUiState())
    val uiState: StateFlow<PracticeHistoryUiState> = _uiState.asStateFlow()
    val wordAudioPlayerState = wordAudioPlayer.state
    private var historyJob: Job? = null
    private var detailJob: Job? = null
    private var wordAudioJob: Job? = null
    private var selectedWord: Pair<String, Int>? = null
    init {
        viewModelScope.launch {
            mainAudioPlayer.state.collect { audioPlayerState ->
                _uiState.update {
                    it.copy(
                        audioPlayerState = audioPlayerState,
                        audioState = if (audioPlayerState.isPlaying) AudioState.PLAYING_RECORD else it.audioState
                    )
                }
            }
        }
    }
    fun getListAttempt(forecastQuestionId: String){
        historyJob?.cancel()
        detailJob?.cancel()
        stopAllAudio()
        historyJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    practiceHistoryState = UiRequestState.Loading,
                    attempts = emptyList(),
                    selectedAttempt = null,
                    expandedId = null,
                    attemptDetailState = UiRequestState.Idle
                )
            }

            try {
                val attempts = attemptUseCase.getListAttempt(forecastQuestionId)
                ensureActive()
                _uiState.update {
                    it.copy(
                        attempts = attempts,
                        practiceHistoryState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                _uiState.update {
                    it.copy(
                        practiceHistoryState = UiRequestState.Error(e as? AppException ?: AppException.Unknow)
                    )
                }
            }
        }
    }

    fun expandItem(resultId: String) {
        detailJob?.cancel()
        stopAllAudio()
        val isCollapsing = _uiState.value.expandedId == resultId
        _uiState.update { state ->
            state.copy(
                expandedId = if (isCollapsing) null else resultId,
                attemptDetailState = if (isCollapsing) UiRequestState.Idle else state.attemptDetailState
            )
        }
        if (!isCollapsing) getAttemptDetail(resultId)
    }

    fun getAttemptDetail(id: String){
        if (_uiState.value.expandedId != id) return
        if (_uiState.value.selectedAttempt?.id == id) {
            _uiState.update { it.copy(attemptDetailState = UiRequestState.Success) }
            return
        }
        detailJob?.cancel()
        stopAllAudio()
        detailJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedAttempt = null,
                    attemptDetailState = UiRequestState.Loading
                )
            }

            try {
                val attempt = attemptUseCase.getAttemptDetail(id)
                ensureActive()
                _uiState.update {
                    it.copy(
                        selectedAttempt = attempt,
                        attemptDetailState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                _uiState.update {
                    it.copy(
                        attemptDetailState = UiRequestState.Error(e as? AppException ?: AppException.Unknow)
                    )
                }
            }
        }
    }

    fun toggleRecordedAudio() {
        val playerState = mainAudioPlayer.state.value
        when {

            playerState.isPlaying -> {
                mainAudioPlayer.pause()

                _uiState.update {
                    it.copy(
                        audioState = AudioState.PAUSED_RECORD
                    )
                }
            }

            !playerState.error && playerState.url == _uiState.value.selectedAttempt?.audioUrl && playerState.duration > 0 -> {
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
        wordAudioPlayer.release()
        mainAudioPlayer.play(path = audioUrl)
        _uiState.update {
            it.copy(
                audioState = AudioState.PLAYING_RECORD
            )
        }
    }

    fun seekRecordedAudio(position: Int) {
        mainAudioPlayer.seekTo(position)
    }

    override fun onCleared() {
        mainAudioPlayer.release()
        wordAudioPlayer.release()
        super.onCleared()
    }

    fun getWordAudio(id: String, wordIndex: Int){
        if (_uiState.value.selectedAttempt?.id != id || _uiState.value.expandedId != id) return
        val key = id to wordIndex
        if (selectedWord == key &&
            (wordAudioJob?.isActive == true || _uiState.value.expectedAudioState == UiRequestState.Success)
        ) return
        wordAudioJob?.cancel()
        wordAudioPlayer.release()
        selectedWord = key
        _uiState.update {
            it.copy(expectedAudioUrl = null, expectedAudioState = UiRequestState.Loading, spokenAudioState = UiRequestState.Idle)
        }
        wordAudioJob = viewModelScope.launch {
            try {
                val audioUrl = attemptUseCase.getWordAudio(id, wordIndex, "6a39327951e4e740bc28e90f")
                ensureActive()
                if (audioUrl.isNullOrBlank()) throw AppException.InvalidServerResponse
                _uiState.update {
                    it.copy(
                        expectedAudioUrl = audioUrl,
                        expectedAudioState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                Log.e("PracticeHistoryVM", "Word audio request failed", e)
                _uiState.update {
                    it.copy(expectedAudioState = UiRequestState.Error(e as? AppException ?: AppException.Unknow))
                }
            }
        }
    }

    fun playExpectedAudio(){
        val url = _uiState.value.expectedAudioUrl ?: return
        try {
            pauseMainAudio()
            wordAudioPlayer.release()
            wordAudioPlayer.play(path = url)
            _uiState.update { it.copy(expectedAudioState = UiRequestState.Success) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            wordAudioPlayer.release()
            Log.e("PracticeHistoryVM", "Expected audio playback failed", e)
            _uiState.update { it.copy(expectedAudioState = UiRequestState.Error(AppException.Unknow)) }
        }
    }

    fun playSpokenAudio(
        startTime: Double,
        endTime: Double
    ) {
        if (startTime < 0 || endTime <= startTime) return
        val audioUrl = _uiState.value.selectedAttempt?.audioUrl ?: return
        try {
            pauseMainAudio()
            wordAudioPlayer.release()
            wordAudioPlayer.playSegment(path = audioUrl, startTime = startTime, endTime = endTime)
            _uiState.update { it.copy(spokenAudioState = UiRequestState.Success) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            wordAudioPlayer.release()
            Log.e("PracticeHistoryVM", "Spoken audio playback failed", e)
            _uiState.update { it.copy(spokenAudioState = UiRequestState.Error(AppException.Unknow)) }
        }
    }

    fun retryExpectedAudio() {
        if (_uiState.value.expectedAudioUrl != null) playExpectedAudio()
        else selectedWord?.let { (id, index) -> getWordAudio(id, index) }
    }

    fun stopWordAudio() {
        wordAudioJob?.cancel()
        selectedWord = null
        wordAudioPlayer.release()
        _uiState.update {
            it.copy(expectedAudioUrl = null, expectedAudioState = UiRequestState.Idle, spokenAudioState = UiRequestState.Idle)
        }
    }

    fun stopAllAudio(clearWordSelection: Boolean = true) {
        mainAudioPlayer.release()
        if (clearWordSelection) stopWordAudio() else wordAudioPlayer.release()
        _uiState.update { it.copy(audioState = AudioState.IDLE) }
    }

    private fun pauseMainAudio() {
        val state = mainAudioPlayer.state.value
        if (state.isLoading || state.error) mainAudioPlayer.release()
        else if (state.isPlaying) mainAudioPlayer.pause()
        _uiState.update { it.copy(audioState = AudioState.PAUSED_RECORD) }
    }
}
