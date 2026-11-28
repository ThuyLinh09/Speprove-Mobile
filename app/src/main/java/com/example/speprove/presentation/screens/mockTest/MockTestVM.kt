package com.example.speprove.presentation.screens.mockTest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.file.AudioPurpose
import com.example.speprove.domain.models.speakingSession.SpeakingSessionMode
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.params.mockTest.CreateNewSessionParams
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PREP_SECONDS = 60
private const val TRANSITION_SECONDS = 3
private const val MIN_RECORDING_SECONDS = 10

@HiltViewModel
class MockTestVM @Inject constructor(
    private val mockTestUseCase: MockTestUseCase,
    private val voiceUseCase: VoiceUseCase,
    private val audioPlayer: AudioPlayer,
    private val audioRecorder: AudioRecorder,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MockTestUiState())
    val uiState = _uiState.asStateFlow()

    private val _lobbyState = MutableStateFlow(MockTestLobbyUiState())
    val lobbyState = _lobbyState.asStateFlow()

    val audioPlayerState = audioPlayer.state
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AudioPlayerState()
        )

    private val _micLevel = MutableStateFlow(0f)
    val micLevel = _micLevel.asStateFlow()
    private val MIC_TEST_DURATION = 5_000L

    private var micTestJob: Job? = null
    private var micLevelJob: Job? = null
    private var recordingPlaybackJob: Job? = null

    private var activeSessionId: String? = null
    private var timerJob: Job? = null
    private var recordingActive = false
    private var recordingPaused = false

    init {
        getVoices()
    }
    fun getVoices() {
        if (_lobbyState.value.isLoadingVoices || _lobbyState.value.voices.isNotEmpty()) return
        viewModelScope.launch {
            _lobbyState.update { it.copy(isLoadingVoices = true, errorMessage = null) }
            try {
                val voices = voiceUseCase.getListVoice()

                _lobbyState.update {
                    it.copy(voices = voices, isLoadingVoices = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _lobbyState.update {
                    it.copy(isLoadingVoices = false, errorMessage = "Không thể tải giọng đọc")
                }
            }
        }
    }

    fun selectVoice(voiceId: String) {
        if (_lobbyState.value.voices.none { it.id == voiceId }) {
            return
        }

        _lobbyState.update {
            it.copy(selectedVoiceId = voiceId)
        }
    }

    fun onTestSpeaker(sampleAudioUrl: String) {
        if (sampleAudioUrl.isBlank()) return

        audioPlayer.stop()

        audioPlayer.play(
            path = sampleAudioUrl
        )
    }

    fun onTestMicrophone() {
        if (_lobbyState.value.audioState != AudioState.IDLE) return

        micTestJob?.cancel()
        micLevelJob?.cancel()

        viewModelScope.launch {
            try {
                audioPlayer.stop()

                _lobbyState.update {
                    it.copy(
                        audioState = AudioState.PLAYING_MIC_TEST,
                        recordedAudio = null,
                        recordingProgress = 0f,
                    )
                }
                _micLevel.value = 0f

                audioRecorder.startRecording()

                micLevelJob = launch {
                    while (_lobbyState.value.audioState == AudioState.PLAYING_MIC_TEST) {
                        val amplitude = audioRecorder.getMaxAmplitude()

                        val level = if (amplitude > 0) {
                            (
                                    (20 * kotlin.math.log10(amplitude / 32767.0) + 60) / 60
                                    ).toFloat().coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        _micLevel.value = level

                        delay(100)
                    }
                }

                micTestJob = launch {
                    delay(MIC_TEST_DURATION)
                    stopMicrophoneTest()
                }
            } catch (e: Exception) {
                micTestJob?.cancel()
                micLevelJob?.cancel()

                _lobbyState.update {
                    it.copy(
                        audioState = AudioState.IDLE,
                        errorMessage = "Không thể kiểm tra micro. Vui lòng thử lại."
                    )
                }
                _micLevel.value = 0f
            }
        }
    }

    private fun stopMicrophoneTest() {
        if (_lobbyState.value.audioState != AudioState.PLAYING_MIC_TEST) return

        micTestJob?.cancel()
        micLevelJob?.cancel()

        try {
            val file = audioRecorder.stopRecording()

            _lobbyState.update {
                it.copy(
                    audioState = AudioState.IDLE,
                    recordedAudio = file
                )
            }
            _micLevel.value =0f

        } catch (e: Exception) {
            _lobbyState.update {
                it.copy(
                    audioState = AudioState.IDLE,
                    errorMessage = "Không thể lưu bản ghi âm."
                )
            }
            _micLevel.value = 0f

        }
    }

    fun onPlayRecording() {
        val file = _lobbyState.value.recordedAudio ?: return

        if (!file.exists() || file.length() == 0L) return

        audioPlayer.play(path = file.absolutePath)
        _lobbyState.update {
            it.copy(
                audioState = AudioState.PLAYING_RECORD
            )
        }
    }

    fun toggleRecordedAudio() {
        when (_lobbyState.value.audioState) {

            AudioState.PLAYING_RECORD -> {
                audioPlayer.pause()

                _lobbyState.update {
                    it.copy(
                        audioState = AudioState.PAUSED_RECORD
                    )
                }
            }

            AudioState.PAUSED_RECORD -> {
                audioPlayer.resume()

                _lobbyState.update {
                    it.copy(
                        audioState = AudioState.PLAYING_RECORD
                    )
                }
            }

            else -> {
                onPlayRecording()
            }
        }
    }

    fun seekRecordedAudio(position: Int) {
        audioPlayer.seekTo(position)
    }

    fun createNewSession(part: SpeakingSessionType) {
        viewModelScope.launch {
            _uiState.update { it.copy(insufficientBalance = false, errorMessage = null) }
            try {
                val session = mockTestUseCase.createNewSession(
                    CreateNewSessionParams(
                        voiceId = lobbyState.value.selectedVoiceId,
                        type = part.value
                    )
                )
                _uiState.update {
                    it.copy(
                        sessionId = session.id,
                        phase = MockTestPhase.FETCHING,
                        errorMessage = null
                    )
                }
                fetchCurrentQuestion()
            }catch (e: AppException){
                _uiState.update {
                    it.copy(
                        phase = MockTestPhase.LOBBY,
                        errorMessage = if (e == AppException.InsufficientBalance) null else e.message,
                        insufficientBalance = e == AppException.InsufficientBalance
                    )
                }
            }
        }
    }

    fun resumeSession(sessionId: String) {
        if (uiState.value.sessionId == sessionId && uiState.value.phase != MockTestPhase.LOBBY) return
        _uiState.update {
            it.copy(
                sessionId = sessionId,
                phase = MockTestPhase.FETCHING,
                errorMessage = null,
                submitError = null
            )
        }
        fetchCurrentQuestion()
    }

    fun fetchCurrentQuestion() {
        timerJob?.cancel()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phase = MockTestPhase.FETCHING,
                    errorMessage = null,
                    submitError = null,
                    failedAudio = null,
                )
            }

            try {
                val sessionId = uiState.value.sessionId
                if(sessionId == null){
                    return@launch
                }
                val response =
                    mockTestUseCase.getCurrentQuestion(sessionId)

                _uiState.update {
                    it.copy(response = response)
                }

                if (response.isFinished) {
                    finishSession(response.instruction)
                    return@launch
                }

                val question = response.question ?: throw AppException.InvalidServerResponse

                _uiState.update {
                    it.copy(
                        question = question,
                        remainingSeconds = 0,
                        elapsedSeconds = 0,
                        isRecording = false,
                        errorMessage = null,
                        submitError = null
                    )
                }

                val instructionUrl = response.instruction
                    ?.takeIf { it.isNotBlank() }

                if (instructionUrl != null) {
                    _uiState.update {
                        it.copy(
                            phase = MockTestPhase.EXAMINER_SPEAKING_INSTRUCTION
                        )
                    }

                    playAudioAndWait(instructionUrl)
                }

                val questionAudioUrl = question.audioUrl
                    ?.takeIf { it.isNotBlank() }

                if (questionAudioUrl != null) {
                    _uiState.update {
                        it.copy(
                            phase = MockTestPhase.EXAMINER_SPEAKING_QUESTION
                        )
                    }

                    playAudioAndWait(questionAudioUrl)
                }

                movePastExaminer(question.part)

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                audioPlayer.stop()

                _uiState.update {
                    it.copy(
                        phase = MockTestPhase.FETCHING,
                        errorMessage = exception.message
                            ?: "Không thể tải hoặc phát câu hỏi. Vui lòng thử lại."
                    )
                }
            }
        }
    }

    private suspend fun finishSession(
        instruction: String?
    ) {
        if (!instruction.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    phase = MockTestPhase.EXAMINER_SPEAKING_INSTRUCTION,
                    errorMessage = null
                )
            }

            playAudioAndWait(instruction)
        }

        _uiState.update {
            it.copy(
//                response = response,
                phase = MockTestPhase.DONE,
                errorMessage = null,
                isRecording = false
            )
        }
    }

    private fun movePastExaminer(part: Int) {
        if (part == 2) {
            startPreparation()
        } else {
            startTransition()
        }
    }

    private fun startPreparation() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(phase = MockTestPhase.PREP, remainingSeconds = PREP_SECONDS)
        }
        timerJob = viewModelScope.launch {
            for (seconds in PREP_SECONDS - 1 downTo 0) {
                delay(1_000)
                _uiState.update { it.copy(remainingSeconds = seconds) }
            }
            startTransition()
        }
    }

    private fun startTransition() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                phase = MockTestPhase.TRANSITION,
                remainingSeconds = TRANSITION_SECONDS,
            )
        }
        timerJob = viewModelScope.launch {
            for (seconds in TRANSITION_SECONDS - 1 downTo 0) {
                delay(1_000)
                _uiState.update { it.copy(remainingSeconds = seconds) }
            }
            startSpeaking()
        }
    }

    private suspend fun playAudioAndWait(url: String) {
        audioPlayer.play(url)

        audioPlayer.state.first {
            it.url == url && (it.isPlaying || it.error)
        }

        val finalState = audioPlayer.state.first {
            it.url == url &&
                    (it.error || (!it.isPlaying && !it.isLoading))
        }

        if (finalState.error) {
            throw IllegalStateException("Không thể phát audio câu hỏi.")
        }
    }
    fun setNotes(value: String) {
        _uiState.update {
            it.copy(notes = value)
        }
    }
    private fun startSpeaking() {
        val part = _uiState.value.question?.part ?: return
        val maxSeconds = when (part) {
            1 -> 30
            2 -> 120
            else -> 45
        }
        audioPlayer.stop()
        try {
            audioRecorder.startRecording()
            recordingActive = true
            _uiState.update {
                it.copy(
                    phase = MockTestPhase.USER_SPEAKING,
                    remainingSeconds = maxSeconds,
                    elapsedSeconds = 0,
                    isRecording = true,
                    errorMessage = null
                )
            }
            timerJob?.cancel()
            startRecordingTimer(maxSeconds)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            recordingActive = false
            _uiState.update {
                it.copy(
                    phase = MockTestPhase.USER_SPEAKING,
                    isRecording = false,
                    errorMessage = exception.message ?: "Không thể bắt đầu ghi âm. Hãy kiểm tra quyền microphone."
                )
            }
        }
    }

    fun retryRecording() {
        if (_uiState.value.phase == MockTestPhase.USER_SPEAKING && !recordingActive) {
            startSpeaking()
        }
    }

    fun resumeRecordingIfNeeded() {
        if (_uiState.value.phase != MockTestPhase.USER_SPEAKING) return
        if (recordingPaused) {
            try {
                audioRecorder.resumeRecording()
                recordingPaused = false
                recordingActive = true
                val remainingSeconds = _uiState.value.remainingSeconds
                _uiState.update { it.copy(isRecording = true, errorMessage = null) }
                startRecordingTimer(remainingSeconds)
            } catch (exception: Exception) {
                recordingActive = false
                recordingPaused = false
                _uiState.update {
                    it.copy(
                        isRecording = false,
                        errorMessage = exception.message ?: "Không thể khôi phục microphone."
                    )
                }
            }
        } else if (!recordingActive) {
            startSpeaking()
        }
    }

    fun pauseRecordingForBackground() {
        if (_uiState.value.phase != MockTestPhase.USER_SPEAKING || !recordingActive) return
        try {
            audioRecorder.pauseRecording()
            timerJob?.cancel()
            recordingActive = false
            recordingPaused = true
            _uiState.update { it.copy(isRecording = false) }
        } catch (exception: Exception) {
            recordingActive = false
            _uiState.update {
                it.copy(
                    isRecording = false,
                    errorMessage = exception.message ?: "Không thể tạm dừng ghi âm."
                )
            }
        }
    }

    private fun startRecordingTimer(secondsRemaining: Int) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            repeat(secondsRemaining.coerceAtLeast(0)) {
                delay(1_000)
                val nextElapsed = _uiState.value.elapsedSeconds + 1
                _uiState.update {
                    it.copy(
                        elapsedSeconds = nextElapsed,
                        remainingSeconds = (it.remainingSeconds - 1).coerceAtLeast(0)
                    )
                }
            }
            stopAndSubmit(autoStop = true)
        }
    }

    fun stopAndSubmit(autoStop: Boolean = false) {
        val current = _uiState.value
        if (current.phase != MockTestPhase.USER_SPEAKING ||
            (!recordingActive && !recordingPaused)
        ) return
        if (!autoStop && current.elapsedSeconds < MIN_RECORDING_SECONDS) return
        timerJob?.cancel()
        if (recordingPaused) {
            audioRecorder.resumeRecording()
            recordingPaused = false
        }
        recordingActive = false
        val audioFile = audioRecorder.stopRecording()
        if (audioFile == null || !audioFile.exists() || audioFile.length() == 0L) {
            audioFile?.delete()
            _uiState.update {
                it.copy(
                    isRecording = false,
                    errorMessage = "Không lưu được câu trả lời. Vui lòng ghi âm lại."
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                phase = MockTestPhase.SUBMITTING,
                isRecording = false,
                failedAudio = audioFile,
                submitError = null
            )
        }
        submitAudio(audioFile)
    }

    fun resubmit() {
        val audioFile = _uiState.value.failedAudio ?: return
        submitAudio(audioFile)
    }

    private fun submitAudio(
        audioFile: java.io.File,
    ) {
        val sessionId = uiState.value.sessionId ?: run {
            _uiState.update {
                it.copy(submitError = "Không tìm thấy phiên thi.")
            }
            return
        }

        val questionId = _uiState.value.question?.id ?: run {
            _uiState.update {
                it.copy(submitError = "Không tìm thấy câu hỏi hiện tại.")
            }
            return
        }

        timerJob?.cancel()

        _uiState.update {
            it.copy(
                phase = MockTestPhase.SUBMITTING,
                submitError = null
            )
        }

        viewModelScope.launch {
            try {
                mockTestUseCase.submitAnswer(
                    audioFile = audioFile,
                    speakingSessionId = sessionId,
                    forecastQuestionId = questionId
                )

                audioFile.delete()

                _uiState.update {
                    it.copy(failedAudio = null)
                }

                fetchCurrentQuestion()

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        phase = MockTestPhase.SUBMITTING,
                        failedAudio = audioFile,
                        submitError = exception.message
                            ?: "Nộp câu trả lời thất bại. Hãy thử lại."
                    )
                }
            }
        }
    }

    fun recordAgain() {
        _uiState.value.failedAudio?.delete()
        _uiState.update { it.copy(failedAudio = null, submitError = null) }
        startSpeaking()
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun dismissInsufficientBalance() {
        _uiState.update { it.copy(insufficientBalance = false) }
    }

    override fun onCleared() {
        timerJob?.cancel()
        audioPlayer.release()
        audioRecorder.cancelRecording()
        super.onCleared()
    }
}
