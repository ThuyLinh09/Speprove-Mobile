package com.example.speprove.presentation.common.components.attempt

import android.util.Log
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AttemptAudioState(
    val recording: AudioPlayerState = AudioPlayerState(),
    val recordedPlaybackErrorUrl: String? = null,
    val expectedAudioUrl: String? = null,
    val expectedAudioState: UiRequestState = UiRequestState.Idle,
    val spokenAudioState: UiRequestState = UiRequestState.Idle
)

class AttemptAudioController @AssistedInject constructor(
    private val attemptUseCase: AttemptUseCase,
    private val voiceUseCase: VoiceUseCase,
    private val mainAudioPlayer: AudioPlayer,
    private val wordAudioPlayer: AudioPlayer,
    @Assisted private val scope: CoroutineScope,
    @Assisted private val currentAttempt: () -> Attempt?
) : AutoCloseable {
    @AssistedFactory
    interface Factory {
        fun create(scope: CoroutineScope, currentAttempt: () -> Attempt?): AttemptAudioController
    }

    private val _state = MutableStateFlow(AttemptAudioState())
    val state = _state.asStateFlow()
    val wordAudioPlayerState = wordAudioPlayer.state
    private var wordAudioJob: Job? = null
    private var selectedWord: Pair<String, Int>? = null

    init {
        scope.launch {
            mainAudioPlayer.state.collect { player ->
                _state.update {
                    it.copy(
                        recording = player,
                        recordedPlaybackErrorUrl = player.url.takeIf { player.error } ?: it.recordedPlaybackErrorUrl
                    )
                }
            }
        }
    }

    fun toggleRecordedAudio() = withRecording { url ->
        val player = mainAudioPlayer.state.value
        val current = player.url == url && !player.error && _state.value.recordedPlaybackErrorUrl != url
        when {
            current && player.isLoading -> return@withRecording
            current && player.isPlaying -> mainAudioPlayer.pause()
            current && player.currentPosition < player.duration -> mainAudioPlayer.resume()
            else -> {
                wordAudioPlayer.release()
                _state.update { it.copy(recordedPlaybackErrorUrl = null) }
                mainAudioPlayer.play(url)
            }
        }
    }

    fun seekRecordedAudio(position: Int) = withRecording { url ->
        if (mainAudioPlayer.state.value.url == url) mainAudioPlayer.seekTo(position)
    }

    private fun recordingUrl() = currentAttempt()?.audioUrl?.takeIf { it.isNotBlank() }

    private inline fun withRecording(action: (String) -> Unit) {
        val url = recordingUrl() ?: return
        try {
            action(url)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("AttemptAudioController", "Recording playback failed", error)
            mainAudioPlayer.release()
            _state.update { it.copy(recordedPlaybackErrorUrl = url) }
        }
    }

    fun getWordAudio(id: String, wordIndex: Int) {
        if (currentAttempt()?.id != id) return
        val key = id to wordIndex
        if (selectedWord == key &&
            (wordAudioJob?.isActive == true || _state.value.expectedAudioState == UiRequestState.Success)
        ) return

        wordAudioJob?.cancel()
        wordAudioPlayer.release()
        selectedWord = key
        _state.update {
            it.copy(
                expectedAudioUrl = null,
                expectedAudioState = UiRequestState.Loading,
                spokenAudioState = UiRequestState.Idle
            )
        }
        wordAudioJob = scope.launch {
            try {
                val audioUrl = attemptUseCase.getWordAudio(id, wordIndex, voiceUseCase.getPreferredVoiceId())
                ensureActive()
                _state.update { it.copy(expectedAudioUrl = audioUrl, expectedAudioState = UiRequestState.Success) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                Log.e("AttemptAudioController", "Word audio request failed", error)
                _state.update {
                    it.copy(expectedAudioState = UiRequestState.Error(error as? AppException ?: AppException.Unknow))
                }
            }
        }
    }

    fun retryExpectedAudio() {
        if (_state.value.expectedAudioUrl != null) playExpectedAudio()
        else selectedWord?.let { (id, index) -> getWordAudio(id, index) }
    }

    fun playExpectedAudio() {
        val url = _state.value.expectedAudioUrl ?: return
        val result = playWordAudio { wordAudioPlayer.play(url) }
        _state.update { it.copy(expectedAudioState = result) }
    }

    fun playSpokenAudio(startTime: Double, endTime: Double) {
        if (startTime < 0 || endTime <= startTime) return
        val url = recordingUrl() ?: return
        val result = playWordAudio { wordAudioPlayer.playSegment(url, startTime, endTime) }
        _state.update { it.copy(spokenAudioState = result) }
    }

    private inline fun playWordAudio(play: () -> Unit): UiRequestState {
        return try {
            val player = mainAudioPlayer.state.value
            if (player.isLoading || player.error) mainAudioPlayer.release()
            else if (player.isPlaying) mainAudioPlayer.pause()
            play()
            UiRequestState.Success
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            wordAudioPlayer.release()
            Log.e("AttemptAudioController", "Word playback failed", error)
            UiRequestState.Error(AppException.Unknow)
        }
    }

    fun stopWordAudio() {
        wordAudioJob?.cancel()
        selectedWord = null
        wordAudioPlayer.release()
        _state.update {
            it.copy(
                expectedAudioUrl = null,
                expectedAudioState = UiRequestState.Idle,
                spokenAudioState = UiRequestState.Idle
            )
        }
    }

    fun stopPlayback() {
        mainAudioPlayer.release()
        wordAudioPlayer.release()
    }

    fun reset() {
        mainAudioPlayer.release()
        stopWordAudio()
        _state.value = AttemptAudioState()
    }

    override fun close() = reset()
}
