package com.example.speprove.presentation.screens.mockTest

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.local.PendingMockTestCreations
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.params.mockTest.CreateNewSessionParams
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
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
internal const val MOCK_TEST_MIC_TEST_SECONDS = 5

@HiltViewModel
class MockTestVM @Inject constructor(
    private val mockTestUseCase: MockTestUseCase,
    private val voiceUseCase: VoiceUseCase,
    private val audioPlayer: AudioPlayer,
    private val audioRecorder: AudioRecorder,
    private val pendingCreations: PendingMockTestCreations,
    @ApplicationContext private val context: Context,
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

    private var micTestJob: Job? = null
    private var voiceJob: Job? = null
    private var createSessionJob: Job? = null
    private var pendingResumedPart: SpeakingSessionType? = null
    private var questionJob: Job? = null
    private var submitJob: Job? = null
    private var lastSessionType: SpeakingSessionType? = null
    private var timerJob: Job? = null
    private var recordingActive = false
    private var recordingPaused = false
    private var screenResumed = false
    private var startingFirstQuestion = false

    init {
        getVoices()
        viewModelScope.launch {
            audioPlayer.state.collect { state ->
                if (!state.error || state.url == null || state != audioPlayer.state.value ||
                    _uiState.value.phase != MockTestPhase.LOBBY
                ) return@collect

                val lobby = _lobbyState.value
                val sampleUrl = lobby.voices.firstOrNull { it.id == lobby.selectedVoiceId }?.sampleAudioUrl
                val retryAction = when (state.url) {
                    lobby.recordedAudio?.absolutePath -> LobbyDeviceAction.PLAY_RECORDING
                    sampleUrl -> LobbyDeviceAction.PLAY_VOICE_SAMPLE
                    else -> return@collect
                }
                reportLobbyDeviceError(retryAction, "Không thể phát âm thanh. Vui lòng thử lại.")
            }
        }
    }
    fun getVoices() {
        if (_lobbyState.value.isLoadingVoices || _lobbyState.value.voices.isNotEmpty()) return
        _lobbyState.update { it.copy(isLoadingVoices = true, voiceLoadingError = null) }
        voiceJob = viewModelScope.launch {
            try {
                val voices = voiceUseCase.getListVoice()
                ensureActive()
                _lobbyState.update {
                    it.copy(voices = voices, isLoadingVoices = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                _lobbyState.update {
                    it.copy(
                        isLoadingVoices = false,
                        voiceLoadingError = errorMessage(e, "Không thể tải giọng đọc. Vui lòng thử lại.")
                    )
                }
            }
        }
    }

    fun selectVoice(voiceId: String) {
        if (!canUseLobbyAudio()) return
        val lobby = _lobbyState.value
        if (lobby.selectedVoiceId == voiceId || lobby.voices.none { it.id == voiceId }) return

        val previousSampleUrl = lobby.voices.firstOrNull { it.id == lobby.selectedVoiceId }?.sampleAudioUrl
        if (!previousSampleUrl.isNullOrBlank() && audioPlayer.state.value.url == previousSampleUrl) {
            audioPlayer.release()
        }

        _lobbyState.update {
            it.copy(
                selectedVoiceId = voiceId,
                deviceError = it.deviceError?.takeUnless { error ->
                    error.retryAction == LobbyDeviceAction.PLAY_VOICE_SAMPLE
                }
            )
        }
    }

    fun onTestSpeaker(sampleAudioUrl: String) {
        if (sampleAudioUrl.isBlank() || !canUseLobbyAudio()) return
        val lobby = _lobbyState.value
        val selectedVoice = lobby.voices.firstOrNull { it.id == lobby.selectedVoiceId }
        if (selectedVoice?.sampleAudioUrl != sampleAudioUrl) return

        try {
            _lobbyState.update { it.copy(deviceError = null) }
            audioPlayer.play(path = sampleAudioUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            audioPlayer.release()
            reportLobbyDeviceError(
                LobbyDeviceAction.PLAY_VOICE_SAMPLE,
                errorMessage(e, "Không thể phát giọng đọc. Vui lòng thử lại.")
            )
        }
    }

    fun onTestMicrophone() {
        if (!canUseLobbyAudio()) return
        micTestJob?.cancel()
        audioPlayer.release()
        discardMicTestRecording()
        _lobbyState.update {
            it.copy(isMicTesting = true, deviceError = null)
        }
        micTestJob = viewModelScope.launch {
            try {
                _micLevel.value = 0f
                audioRecorder.startRecording()
                repeat(MOCK_TEST_MIC_TEST_SECONDS * 10) {
                    val amplitude = audioRecorder.getMaxAmplitude()
                    val level = if (amplitude > 0) {
                        ((20 * kotlin.math.log10(amplitude / 32767.0) + 60) / 60)
                            .toFloat().coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    _micLevel.value = level
                    delay(100)
                }
                val file = audioRecorder.stopRecording()
                if (file == null || !file.isFile || !file.canRead() || file.length() == 0L) {
                    file?.delete()
                    throw IllegalStateException("Empty microphone test recording")
                }
                _lobbyState.update {
                    it.copy(isMicTesting = false, recordedAudio = file)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                audioRecorder.cancelRecording()
                _lobbyState.update {
                    it.copy(
                        isMicTesting = false,
                        deviceError = LobbyDeviceError(
                            errorMessage(e, "Không thể kiểm tra micro. Vui lòng thử lại."),
                            LobbyDeviceAction.TEST_MICROPHONE
                        )
                    )
                }
            } finally {
                _micLevel.value = 0f
            }
        }
    }

    fun toggleRecordedAudio() {
        if (!canUseLobbyAudio()) return
        val file = _lobbyState.value.recordedAudio ?: return
        val player = audioPlayer.state.value
        val path = file.absolutePath
        if (!file.isFile || !file.canRead() || file.length() == 0L) {
            if (player.url == path) audioPlayer.release()
            discardMicTestRecording()
            reportLobbyDeviceError(
                LobbyDeviceAction.TEST_MICROPHONE,
                context.getString(R.string.mock_test_microphone_recording_unavailable)
            )
            return
        }
        if (player.url == path && player.isLoading) return
        try {
            when {
                player.url == path && player.isPlaying -> audioPlayer.pause()
                player.url == path && player.currentPosition < player.duration && !player.error ->
                    audioPlayer.resume()
                else -> {
                    audioPlayer.play(path)
                    _lobbyState.update { it.copy(deviceError = null) }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            audioPlayer.release()
            reportLobbyDeviceError(
                LobbyDeviceAction.PLAY_RECORDING,
                errorMessage(e, "Không thể phát bản ghi thử.")
            )
        }
    }

    private fun reportLobbyDeviceError(action: LobbyDeviceAction, message: String) {
        _lobbyState.update { it.copy(deviceError = LobbyDeviceError(message, action)) }
    }

    fun seekRecordedAudio(position: Int) {
        if (!canUseLobbyAudio()) return
        val path = _lobbyState.value.recordedAudio?.absolutePath ?: return
        val player = audioPlayer.state.value
        if (player.url != path || player.isLoading || player.duration <= 0 || player.error) return
        audioPlayer.seekTo(position)
    }

    fun createNewSession(part: SpeakingSessionType) {
        if (_uiState.value.sessionCreationRecovery != null || pendingCreations.contains(part)) {
            checkActiveSessionAfterCreationError(part)
            return
        }
        requestNewSession(part)
    }

    fun checkPendingSessionOnLobbyEntry(part: SpeakingSessionType) {
        if (_uiState.value.sessionCreationRecovery == null && pendingCreations.contains(part)) {
            checkActiveSessionAfterCreationError(part)
        }
    }

    fun checkActiveSessionAfterCreationError(part: SpeakingSessionType) {
        if (_uiState.value.sessionCreationRecovery == null && !pendingCreations.contains(part)) return
        launchSessionCreationAction {
            _uiState.update { it.copy(sessionCreationRecovery = SessionCreationRecovery.CheckAgain) }
            showSessionCreationRecovery(findSessionCreationRecovery(part))
        }
    }

    fun retryCreatingSession(part: SpeakingSessionType) {
        if (_uiState.value.sessionCreationRecovery != SessionCreationRecovery.NoMatchingSession) return
        requestNewSession(part, checkActiveFirst = true)
    }

    private fun requestNewSession(part: SpeakingSessionType, checkActiveFirst: Boolean = false) {
        launchSessionCreationAction {
            if (checkActiveFirst) {
                val recovery = findSessionCreationRecovery(part)
                if (recovery != SessionCreationRecovery.NoMatchingSession) {
                    showSessionCreationRecovery(recovery)
                    return@launchSessionCreationAction
                }
            }

            _uiState.update { it.copy(sessionCreationRecovery = null) }
            lastSessionType = part
            try {
                pendingCreations.markPending(part)
                val session = mockTestUseCase.createNewSession(
                    CreateNewSessionParams(
                        voiceId = lobbyState.value.selectedVoiceId,
                        type = part.value
                    )
                )
                ensureActive()
                if (session.id.isNullOrBlank()) throw AppException.InvalidServerResponse
                pendingCreations.clear(part)
                discardMicTestRecording()
                startingFirstQuestion = true
                _uiState.update {
                    it.copy(
                        sessionId = session.id,
                        phase = MockTestPhase.FETCHING,
                        errorMessage = null,
                        createSessionState = UiRequestState.Success,
                        questionState = UiRequestState.Loading
                    )
                }
                fetchCurrentQuestion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = e as? AppException ?: AppException.Unknow
                if (creationResultIsUncertain(error)) {
                    _uiState.update { it.copy(sessionCreationRecovery = SessionCreationRecovery.CheckAgain) }
                    showSessionCreationRecovery(findSessionCreationRecovery(part))
                    return@launchSessionCreationAction
                }
                if (!checkActiveFirst) pendingCreations.clear(part)
                _uiState.update {
                    it.copy(
                        phase = MockTestPhase.LOBBY,
                        errorMessage = if (e == AppException.InsufficientBalance) null
                            else errorMessage(e, "Không thể tạo phiên thi. Vui lòng thử lại."),
                        insufficientBalance = e == AppException.InsufficientBalance,
                        createSessionState = UiRequestState.Error(error)
                    )
                }
            }
        }
    }

    private fun launchSessionCreationAction(action: suspend CoroutineScope.() -> Unit) {
        val state = _uiState.value
        if (state.phase != MockTestPhase.LOBBY || state.createSessionState == UiRequestState.Loading ||
            createSessionJob?.isActive == true
        ) return

        stopLobbyAudio()
        _uiState.update {
            it.copy(createSessionState = UiRequestState.Loading, insufficientBalance = false, errorMessage = null)
        }
        createSessionJob = viewModelScope.launch(block = action)
    }

    private suspend fun findSessionCreationRecovery(part: SpeakingSessionType): SessionCreationRecovery {
        return try {
            val session = mockTestUseCase.getActiveSpeakingSession()
                ?.takeIf { it.type == part.value && it.id.isNotBlank() }
            currentCoroutineContext().ensureActive()
            if (session == null) SessionCreationRecovery.NoMatchingSession
            else SessionCreationRecovery.Resume(session.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Log.w("MockTestVM", "Could not check for an active speaking session", e)
            SessionCreationRecovery.CheckAgain
        }
    }

    private fun showSessionCreationRecovery(recovery: SessionCreationRecovery) {
        _uiState.update {
            it.copy(createSessionState = UiRequestState.Idle, sessionCreationRecovery = recovery)
        }
    }

    private fun creationResultIsUncertain(error: AppException): Boolean = when (error) {
        AppException.NetworkUnavailable,
        AppException.ServiceTimeout,
        AppException.InvalidServerResponse,
        AppException.InternalServer,
        AppException.ExternalService,
        AppException.Unknow -> true
        else -> false
    }

    fun resumeSession(sessionId: String, part: SpeakingSessionType) {
        if (sessionId.isBlank() || submitJob?.isActive == true) return
        if (uiState.value.sessionId == sessionId && uiState.value.phase != MockTestPhase.LOBBY &&
            !(uiState.value.phase == MockTestPhase.FETCHING && uiState.value.questionState == UiRequestState.Idle)
        ) return
        startingFirstQuestion = false
        pendingResumedPart = part.takeIf(pendingCreations::contains)
        createSessionJob?.cancel()
        questionJob?.cancel()
        timerJob?.cancel()
        stopLobbyAudio()
        discardMicTestRecording()
        if (recordingActive || recordingPaused) audioRecorder.cancelRecording()
        recordingActive = false
        recordingPaused = false
        _uiState.value = MockTestUiState(sessionId = sessionId, phase = MockTestPhase.FETCHING)
        fetchCurrentQuestion()
    }

    fun onScreenResumed() {
        screenResumed = true
        val state = _uiState.value
        if (startingFirstQuestion && state.phase == MockTestPhase.FETCHING &&
            state.questionState == UiRequestState.Loading
        ) {
            fetchCurrentQuestion()
        }
    }

    fun onScreenPaused() {
        screenResumed = false
        if (!startingFirstQuestion) return

        val state = _uiState.value
        if (state.questionState is UiRequestState.Error || state.phase == MockTestPhase.USER_SPEAKING) return

        questionJob?.cancel()
        questionJob = null
        timerJob?.cancel()
        audioPlayer.release()
        _uiState.update {
            it.copy(phase = MockTestPhase.FETCHING, questionState = UiRequestState.Loading)
        }
    }

    fun fetchCurrentQuestion() {
        if (startingFirstQuestion && !screenResumed) return
        val sessionId = _uiState.value.sessionId ?: return
        if (questionJob?.isActive == true || recordingActive || recordingPaused || _uiState.value.failedAudio != null) return
        timerJob?.cancel()
        audioPlayer.release()
        questionJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phase = MockTestPhase.FETCHING,
                    errorMessage = null,
                    submitError = null,
                    questionState = UiRequestState.Loading,
                    question = null,
                    response = null,
                    isRecording = false,
                )
            }

            try {
                val response =
                    mockTestUseCase.getCurrentQuestion(sessionId)
                ensureActive()
                pendingResumedPart?.let { part ->
                    pendingCreations.clear(part)
                    pendingResumedPart = null
                }
                _uiState.update {
                    it.copy(response = response, questionState = UiRequestState.Success)
                }

                if (response.isFinished) {
                    finishSession(response.instruction)
                    startingFirstQuestion = false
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
                ensureActive()
                timerJob?.cancel()
                audioPlayer.release()

                _uiState.update {
                    it.copy(
                        phase = MockTestPhase.FETCHING,
                        errorMessage = errorMessage(exception, "Không thể tải hoặc phát câu hỏi. Vui lòng thử lại."),
                        questionState = UiRequestState.Error(exception as? AppException ?: AppException.Unknow)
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
        try {
            withTimeout(120_000L) {
                audioPlayer.play(url)
                val finalState = audioPlayer.state.first {
                    it.url == url && !it.isLoading && !it.isPlaying
                }
                if (finalState.error) throw IllegalStateException("Question audio playback failed")
            }
        } catch (e: TimeoutCancellationException) {
            throw AppException.ServiceTimeout
        }
    }
    fun setNotes(value: String) {
        _uiState.update {
            it.copy(notes = value)
        }
    }
    private fun startSpeaking() {
        if (recordingActive || _uiState.value.failedAudio != null || submitJob?.isActive == true) return
        val part = _uiState.value.question?.part ?: return
        val maxSeconds = when (part) {
            1 -> 30
            2 -> 120
            else -> 45
        }
        timerJob?.cancel()
        audioPlayer.release()
        try {
            audioRecorder.startRecording()
            startingFirstQuestion = false
            recordingActive = true
            recordingPaused = false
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
            audioRecorder.cancelRecording()
            recordingActive = false
            recordingPaused = false
            _uiState.update {
                it.copy(
                    phase = MockTestPhase.USER_SPEAKING,
                    isRecording = false,
                    errorMessage = errorMessage(exception, "Không thể bắt đầu ghi âm. Hãy kiểm tra quyền microphone.")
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
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                timerJob?.cancel()
                audioRecorder.cancelRecording()
                recordingActive = false
                recordingPaused = false
                _uiState.update {
                    it.copy(
                        isRecording = false,
                        errorMessage = errorMessage(exception, "Không thể khôi phục microphone. Vui lòng ghi âm lại.")
                    )
                }
            }
        } else if (!recordingActive) {
            startSpeaking()
        }
    }

    fun pauseRecordingForBackground() {
        if (_uiState.value.phase != MockTestPhase.USER_SPEAKING || !recordingActive) return
        timerJob?.cancel()
        try {
            audioRecorder.pauseRecording()
            timerJob?.cancel()
            recordingActive = false
            recordingPaused = true
            _uiState.update { it.copy(isRecording = false) }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            audioRecorder.cancelRecording()
            recordingActive = false
            recordingPaused = false
            _uiState.update {
                it.copy(
                    isRecording = false,
                    errorMessage = errorMessage(exception, "Không thể tạm dừng ghi âm. Vui lòng ghi âm lại.")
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
        val audioFile = try {
            if (recordingPaused) audioRecorder.resumeRecording()
            audioRecorder.stopRecording()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            audioRecorder.cancelRecording()
            _uiState.update {
                it.copy(isRecording = false, errorMessage = errorMessage(e, "Không lưu được câu trả lời. Vui lòng ghi âm lại."))
            }
            return
        } finally {
            recordingActive = false
            recordingPaused = false
        }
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
        if (submitJob?.isActive == true || _uiState.value.submitState == UiRequestState.Loading) return
        if (!audioFile.exists() || audioFile.length() == 0L) {
            _uiState.update {
                it.copy(submitState = UiRequestState.Error(AppException.InvalidServerResponse),
                    submitError = "Không tìm thấy bản ghi. Vui lòng ghi âm lại.")
            }
            return
        }
        val sessionId = uiState.value.sessionId ?: run {
            _uiState.update {
                it.copy(submitError = "Không tìm thấy phiên thi.",
                    submitState = UiRequestState.Error(AppException.InvalidServerResponse))
            }
            return
        }

        val questionId = _uiState.value.question?.id ?: run {
            _uiState.update {
                it.copy(submitError = "Không tìm thấy câu hỏi hiện tại.",
                    submitState = UiRequestState.Error(AppException.InvalidServerResponse))
            }
            return
        }

        timerJob?.cancel()

        _uiState.update {
            it.copy(
                phase = MockTestPhase.SUBMITTING,
                submitError = null,
                errorMessage = null,
                submitState = UiRequestState.Loading
            )
        }

        submitJob = viewModelScope.launch {
            try {
                mockTestUseCase.submitAnswer(
                    audioFile = audioFile,
                    speakingSessionId = sessionId,
                    forecastQuestionId = questionId
                )
                ensureActive()
                audioFile.delete()

                _uiState.update {
                    it.copy(failedAudio = null, submitState = UiRequestState.Success)
                }

                fetchCurrentQuestion()

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                ensureActive()
                _uiState.update {
                    it.copy(
                        phase = MockTestPhase.SUBMITTING,
                        failedAudio = audioFile,
                        submitError = errorMessage(exception, "Nộp câu trả lời thất bại. Hãy thử lại."),
                        submitState = UiRequestState.Error(exception as? AppException ?: AppException.Unknow)
                    )
                }
            }
        }
    }

    fun recordAgain() {
        if (submitJob?.isActive == true || _uiState.value.submitState == UiRequestState.Loading) return
        _uiState.value.failedAudio?.delete()
        _uiState.update { it.copy(failedAudio = null, submitError = null, submitState = UiRequestState.Idle) }
        startSpeaking()
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun dismissInsufficientBalance() {
        _uiState.update { it.copy(insufficientBalance = false) }
    }

    fun retryCurrentAction() {
        when (_uiState.value.phase) {
            MockTestPhase.LOBBY -> lastSessionType?.let(::createNewSession)
            MockTestPhase.USER_SPEAKING -> retryRecording()
            MockTestPhase.FETCHING, MockTestPhase.EXAMINER_SPEAKING_INSTRUCTION,
            MockTestPhase.EXAMINER_SPEAKING_QUESTION -> fetchCurrentQuestion()
            else -> dismissError()
        }
    }

    private fun canUseLobbyAudio(): Boolean = _uiState.value.phase == MockTestPhase.LOBBY &&
        _uiState.value.createSessionState != UiRequestState.Loading &&
        !_lobbyState.value.isMicTesting

    private fun stopLobbyAudio() {
        micTestJob?.cancel()
        if (_lobbyState.value.isMicTesting) audioRecorder.cancelRecording()
        audioPlayer.release()
        _micLevel.value = 0f
        _lobbyState.update { it.copy(isMicTesting = false) }
    }

    private fun discardMicTestRecording() {
        val file = _lobbyState.value.recordedAudio ?: return
        _lobbyState.update { it.copy(recordedAudio = null) }
        runCatching { file.delete() }.onFailure {
            Log.w("MockTestVM", "Could not delete the microphone test recording", it)
        }
    }

    private fun errorMessage(error: Exception, fallback: String): String {
        val appError = when (error) {
            is AppException -> error
            is SecurityException -> AppException.PermissionDenied
            else -> null
        }
        if (appError != null) return context.getString(ErrorMessageProvider.get(appError))
        Log.e("MockTestVM", fallback, error)
        return fallback
    }

    fun stopWork(isChangingConfigurations: Boolean = false) {
        val state = _uiState.value
        if (isChangingConfigurations &&
            (startingFirstQuestion || state.createSessionState == UiRequestState.Loading ||
                (state.createSessionState == UiRequestState.Success && state.phase == MockTestPhase.FETCHING))
        ) return
        startingFirstQuestion = false
        voiceJob?.cancel()
        createSessionJob?.cancel()
        questionJob?.cancel()
        submitJob?.cancel()
        timerJob?.cancel()
        stopLobbyAudio()
        if (!isChangingConfigurations) discardMicTestRecording()
        if (recordingActive || recordingPaused) audioRecorder.cancelRecording()
        recordingActive = false
        recordingPaused = false
        _lobbyState.update { it.copy(isLoadingVoices = false) }
        _uiState.update {
            it.copy(
                phase = if (it.sessionId != null && it.phase != MockTestPhase.DONE && it.phase != MockTestPhase.SUBMITTING)
                    MockTestPhase.FETCHING else it.phase,
                isRecording = false,
                createSessionState = if (it.createSessionState == UiRequestState.Loading) UiRequestState.Idle else it.createSessionState,
                questionState = if (it.questionState is UiRequestState.Error) it.questionState else UiRequestState.Idle,
                submitState = if (it.submitState == UiRequestState.Loading) UiRequestState.Idle else it.submitState
            )
        }
    }

    override fun onCleared() {
        stopWork()
        audioRecorder.cancelRecording()
        super.onCleared()
    }
}
