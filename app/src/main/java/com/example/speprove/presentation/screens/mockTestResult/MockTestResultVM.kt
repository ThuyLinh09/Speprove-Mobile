package com.example.speprove.presentation.screens.mockTestResult

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.local.ViewedMockTestResults
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.practice.AudioState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collect
import javax.inject.Inject

@HiltViewModel
class MockTestResultVM @Inject constructor(
    private val mockTestUseCase: MockTestUseCase,
    private val attemptUseCase: AttemptUseCase,
    private val voiceUseCase: VoiceUseCase,
    private val viewedResults: ViewedMockTestResults,
    private val mainAudioPlayer: AudioPlayer,
    private val wordAudioPlayer: AudioPlayer

    ) : ViewModel() {
    private val _uiState = MutableStateFlow(MockTestResultUiState())
    val uiState = _uiState.asStateFlow()
    val wordAudioPlayerState = wordAudioPlayer.state
    private var loadJob: Job? = null
    private var detailJob: Job? = null
    private var wordAudioJob: Job? = null
    private var selectedWord: Pair<String, Int>? = null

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
        loadJob?.cancel()
        detailJob?.cancel()
        stopAllAudio()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(resultState = UiRequestState.Loading, session = null, selectedAttempt = null,
                    expandedId = null, attemptDetailState = UiRequestState.Idle)
            }
            try {
                val session = mockTestUseCase.getSpeakingSession(sessionId)
                ensureActive()
                if (session.status == 3) viewedResults.markViewed(session.id)
                _uiState.update {
                    it.copy(
                        resultState = UiRequestState.Success,
                        session = session
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                _uiState.update {
                    it.copy(resultState = UiRequestState.Error(error as? AppException ?: AppException.Unknow))
                }
            }
        }
    }

    fun expandItem(resultId: String) {
        detailJob?.cancel()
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
        if (_uiState.value.expandedId != id) return
        if (_uiState.value.selectedAttempt?.id == id) {
            _uiState.update { it.copy(attemptDetailState = UiRequestState.Success) }
            return
        }
        detailJob?.cancel()
        stopAllAudio()
        detailJob = viewModelScope.launch {
            _uiState.update { it.copy(selectedAttempt = null, attemptDetailState = UiRequestState.Loading) }

            try {
                val attempt = attemptUseCase.getAttemptDetail(id)
                ensureActive()
                _uiState.update {
                    it.copy(
                        selectedAttempt = attempt,
                        attemptDetailState = UiRequestState.Success
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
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
            !playerState.error && playerState.url == _uiState.value.selectedAttempt?.audioUrl && playerState.duration > 0 -> {
                mainAudioPlayer.resume()
                _uiState.update { it.copy(audioState = AudioState.PLAYING_RECORD) }
            }
            else -> playAudio()
        }
    }
    fun playAudio(){
        val audioUrl = _uiState.value.selectedAttempt?.audioUrl ?: return
        wordAudioPlayer.release()
        mainAudioPlayer.play(path = audioUrl)
        _uiState.update { it.copy(audioState = AudioState.PLAYING_RECORD) }
    }
    fun seekRecordedAudio(position: Int) {
        mainAudioPlayer.seekTo(position)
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
            Log.e("MockTestResultVM", "Expected audio playback failed", e)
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
            Log.e("MockTestResultVM", "Spoken audio playback failed", e)
            _uiState.update { it.copy(spokenAudioState = UiRequestState.Error(AppException.Unknow)) }
        }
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
                val audioUrl = attemptUseCase.getWordAudio(id, wordIndex, voiceUseCase.getPreferredVoiceId())
                ensureActive()
                if (audioUrl.isNullOrBlank()) throw AppException.InvalidServerResponse
                _uiState.update {
                    it.copy(
                        expectedAudioUrl = audioUrl,
                        expectedAudioState = UiRequestState.Success
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (e: Exception) {
                ensureActive()
                Log.e("MockTestResultVM", "Word audio request failed", e)
                _uiState.update {
                    it.copy(expectedAudioState = UiRequestState.Error(e as? AppException ?: AppException.Unknow))
                }
            }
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

    fun stopAllAudio() {
        mainAudioPlayer.release()
        stopWordAudio()
        _uiState.update { it.copy(audioState = AudioState.IDLE) }
    }

    override fun onCleared() {
        mainAudioPlayer.release()
        wordAudioPlayer.release()
        super.onCleared()
    }

    private fun pauseMainAudio() {
        val state = mainAudioPlayer.state.value
        if (state.isLoading || state.error) mainAudioPlayer.release()
        else if (state.isPlaying) mainAudioPlayer.pause()
        _uiState.update { it.copy(audioState = AudioState.PAUSED_RECORD) }
    }
}
