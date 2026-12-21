package com.example.speprove.presentation.screens.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.audio.MicrophoneInput
import com.example.speprove.data.audio.MicrophoneInputs
import com.example.speprove.data.audio.isUsableRecording
import com.example.speprove.data.audio.seekRecording
import com.example.speprove.data.audio.toggleRecording
import com.example.speprove.presentation.common.audio.awaitMicrophoneSample
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

internal data class MicrophoneSettingsState(
    val devices: List<MicrophoneInput> = emptyList(),
    val selectedKey: String? = null,
    val routed: MicrophoneInput? = null,
    val testing: Boolean = false,
    val level: Float = 0f,
    val sample: File? = null,
    val error: Int? = null
) {
    val missing get() = selectedKey != null && devices.none { it.key == selectedKey }
}

@HiltViewModel
internal class MicrophoneSettingsVM @Inject constructor(
    private val inputs: MicrophoneInputs,
    private val recorder: AudioRecorder,
    private val player: AudioPlayer
) : ViewModel() {
    private val _state = MutableStateFlow(MicrophoneSettingsState())
    val state = _state.asStateFlow()
    val playback = player.state
    private var testJob: Job? = null

    suspend fun observeDevices() {
        _state.value = MicrophoneSettingsState(selectedKey = inputs.selectedKey)
        inputs.available.collect { devices ->
            val current = _state.value
            if (current.selectedKey != null && !current.missing && devices.none { it.key == current.selectedKey }) {
                discardSample()
            }
            _state.update { it.copy(devices = devices) }
        }
    }

    fun select(key: String?) {
        if (_state.value.selectedKey == key || _state.value.testing) return
        discardSample()
        _state.update { it.copy(selectedKey = key) }
    }

    fun save() {
        inputs.selectedKey = _state.value.selectedKey
    }

    fun test() {
        if (_state.value.testing) return
        discardSample()
        _state.update { it.copy(testing = true) }
        testJob = viewModelScope.launch {
            try {
                recorder.startRecording(inputs.resolve(_state.value.selectedKey))
                val sample = recorder.awaitMicrophoneSample { level ->
                    val routed = recorder.routedInput()?.let(inputs::describe)
                    _state.update { it.copy(level = level, routed = routed ?: it.routed) }
                }
                _state.update { it.copy(testing = false, level = 0f, sample = sample) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                stop()
                _state.update { it.copy(error = R.string.mock_test_microphone_check_failed) }
            }
        }
    }

    fun togglePlayback() {
        val file = _state.value.sample ?: return
        if (!file.isUsableRecording()) {
            discardSample()
            _state.update { it.copy(error = R.string.mock_test_microphone_recording_unavailable) }
            return
        }
        try {
            player.toggleRecording(file)
            _state.update { it.copy(error = null) }
        } catch (e: Exception) {
            player.release()
            _state.update { it.copy(error = R.string.mock_test_microphone_playback_failed) }
        }
    }

    fun seek(position: Int) = player.seekRecording(_state.value.sample, position)

    fun stop() {
        testJob?.cancel()
        if (_state.value.testing) recorder.cancelRecording()
        player.release()
        _state.update { it.copy(testing = false, level = 0f) }
    }

    fun discardSample() {
        stop()
        _state.value.sample?.delete()
        _state.update { it.copy(sample = null, routed = null, error = null) }
    }

    override fun onCleared() {
        discardSample()
    }
}
