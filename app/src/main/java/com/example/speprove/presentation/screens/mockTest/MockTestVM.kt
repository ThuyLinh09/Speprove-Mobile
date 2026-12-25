package com.example.speprove.presentation.screens.mockTest

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.audio.RecordingPlayback
import com.example.speprove.data.audio.isUsableRecording
import com.example.speprove.data.audio.seekRecording
import com.example.speprove.data.audio.toggleRecording
import com.example.speprove.data.local.PendingMockTestAnswers
import com.example.speprove.data.local.PendingMockTestCreations
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.data.remote.socket.MockTestSocketClient
import com.example.speprove.data.remote.socket.MockTestSocketClient.Update
import com.example.speprove.domain.params.mockTest.CreateNewSessionParams
import com.example.speprove.domain.useCases.CreditUseCase
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.PricingStateHolder
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.audio.awaitMicrophoneSample
import com.example.speprove.presentation.common.recordingRejection
import com.example.speprove.presentation.common.utils.playVoiceSample
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class MockTestVM @Inject constructor(
    private val mockTestUseCase: MockTestUseCase,
    private val voiceUseCase: VoiceUseCase,
    private val audioPlayer: AudioPlayer,
    private val audioRecorder: AudioRecorder,
    private val pendingCreations: PendingMockTestCreations,
    private val pendingAnswers: PendingMockTestAnswers,
    @param:ApplicationContext private val context: Context,
    private val socket: MockTestSocketClient,
    private val credits: CreditUseCase,
) : ViewModel() {
    val pricing = PricingStateHolder(viewModelScope, credits)
    private val _uiState = MutableStateFlow(MockTestUiState())
    val uiState = _uiState.asStateFlow()

    private val _lobbyState = MutableStateFlow(MockTestLobbyUiState())
    val lobbyState = _lobbyState.asStateFlow()

    val audioPlayerState = audioPlayer.state

    private val _micLevel = MutableStateFlow(0f)
    val micLevel = _micLevel.asStateFlow()

    private var micTestJob: Job? = null
    private var voiceJob: Job? = null
    private var createSessionJob: Job? = null
    private var pendingResumedPart: SpeakingSessionType? = null
    private var questionJob: Job? = null
    private var submitJob: Job? = null
    private var lastSessionType: SpeakingSessionType? = null
    private var sampleJob: Job? = null
    private val screenResumed = MutableStateFlow(false)
    private val answerTimer = MockTestAnswerTimer(
        scope = viewModelScope,
        isResumed = { screenResumed.value },
        onProgress = ::updateAnswerProgress,
        onExpired = { confirm -> finishAnswer(timeExpired = true, confirmSubmission = confirm) }
    )
    private val pendingAnswer = MockTestPendingAnswerController(
        store = pendingAnswers,
        mockTests = mockTestUseCase,
        onUploaded = { status -> _uiState.update { it.copy(recordingStatus = status) } },
        onSubmitted = ::completeAnswerSubmission,
        onSessionFailed = ::stopFailedSession
    )

    init {
        viewModelScope.launch {
            audioPlayer.state.collect { state ->
                if (!state.error || state.url == null || state != audioPlayer.state.value ||
                    _uiState.value.phase != MockTestPhase.LOBBY
                ) return@collect

                if (state.url == _lobbyState.value.recordedAudio?.absolutePath) {
                    reportLobbyDeviceError(
                        LobbyDeviceAction.PLAY_RECORDING,
                        context.getString(R.string.practice_audio_playback_error)
                    )
                }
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
                        voiceLoadingError = errorMessage(e, R.string.mock_test_load_voices_failed)
                    )
                }
            }
        }
    }

    fun selectVoice(voiceId: String) {
        if (!canUseLobbyAudio()) return
        val lobby = _lobbyState.value
        if (lobby.selectedVoiceId == voiceId || lobby.voices.none { it.id == voiceId }) return

        stopVoiceSample()

        _lobbyState.update {
            it.copy(
                selectedVoiceId = voiceId,
                deviceError = it.deviceError?.takeUnless { error ->
                    error.retryAction == LobbyDeviceAction.PLAY_VOICE_SAMPLE
                }
            )
        }
    }

    fun onTestSpeaker() {
        if (!canUseLobbyAudio()) return
        val lobby = _lobbyState.value
        val voiceId = lobby.selectedVoiceId ?: return
        if (lobby.isLoadingSample) return
        sampleJob?.cancel()
        audioPlayer.release()
        _lobbyState.update { it.copy(isLoadingSample = true, deviceError = null) }
        sampleJob = viewModelScope.launch {
            val success = audioPlayer.playVoiceSample({ voiceUseCase.getSampleAudioUrl(voiceId) }) {
                _lobbyState.update { it.copy(isLoadingSample = false) }
            }
            audioPlayer.release()
            if (!success) {
                _lobbyState.update { it.copy(isLoadingSample = false) }
                reportLobbyDeviceError(LobbyDeviceAction.PLAY_VOICE_SAMPLE, context.getString(R.string.voice_playback_error))
            }
        }
    }

    private fun stopVoiceSample() {
        if (sampleJob?.isActive != true) return
        sampleJob?.cancel()
        audioPlayer.release()
        _lobbyState.update { it.copy(isLoadingSample = false) }
    }

    fun onTestMicrophone() {
        if (!canUseLobbyAudio()) return
        stopVoiceSample()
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
                val file = audioRecorder.awaitMicrophoneSample { _micLevel.value = it }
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
                            errorMessage(e, R.string.mock_test_microphone_check_failed),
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
        stopVoiceSample()
        if (!file.isUsableRecording()) {
            if (audioPlayer.state.value.url == file.absolutePath) audioPlayer.release()
            discardMicTestRecording()
            reportLobbyDeviceError(
                LobbyDeviceAction.TEST_MICROPHONE,
                context.getString(R.string.mock_test_microphone_recording_unavailable)
            )
            return
        }
        try {
            if (audioPlayer.toggleRecording(file) == RecordingPlayback.STARTED) {
                _lobbyState.update { it.copy(deviceError = null) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            audioPlayer.release()
            reportLobbyDeviceError(
                LobbyDeviceAction.PLAY_RECORDING,
                errorMessage(e, R.string.mock_test_microphone_playback_failed)
            )
        }
    }

    private fun reportLobbyDeviceError(action: LobbyDeviceAction, message: String) {
        _lobbyState.update { it.copy(deviceError = LobbyDeviceError(message, action)) }
    }

    fun seekRecordedAudio(position: Int) {
        if (!canUseLobbyAudio()) return
        audioPlayer.seekRecording(_lobbyState.value.recordedAudio, position)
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
        val cost = pricing.state.value.prices?.mock?.get(part) ?: return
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
            var creationRequested = false
            try {
                credits.requireSufficientBalance(cost)
                ensureActive()
                pendingCreations.markPending(part)
                creationRequested = true
                val session = mockTestUseCase.createNewSession(
                    CreateNewSessionParams(
                        voiceId = lobbyState.value.selectedVoiceId,
                        type = part
                    )
                )
                ensureActive()
                if (session.id.isNullOrBlank()) throw AppException.InvalidServerResponse
                pendingCreations.clear(part)
                discardMicTestRecording()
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
                if (creationRequested && creationResultIsUncertain(error)) {
                    _uiState.update { it.copy(sessionCreationRecovery = SessionCreationRecovery.CheckAgain) }
                    showSessionCreationRecovery(findSessionCreationRecovery(part))
                    return@launchSessionCreationAction
                }
                if (creationRequested && !checkActiveFirst) pendingCreations.clear(part)
                _uiState.update {
                    it.copy(
                        phase = MockTestPhase.LOBBY,
                        errorMessage = when {
                            error == AppException.InsufficientBalance -> null
                            creationRequested -> errorMessage(e, R.string.mock_test_create_session_failed)
                            else -> errorMessage(e, R.string.mock_test_check_balance_failed)
                        },
                        createSessionState = UiRequestState.Error(error)
                    )
                }
            }
        }
    }

    private fun launchSessionCreationAction(action: suspend CoroutineScope.() -> Unit) {
        val state = _uiState.value
        if (state.phase != MockTestPhase.LOBBY || state.insufficientBalance ||
            state.createSessionState == UiRequestState.Loading ||
            createSessionJob?.isActive == true
        ) return

        stopLobbyAudio()
        _uiState.update {
            it.copy(createSessionState = UiRequestState.Loading, errorMessage = null)
        }
        createSessionJob = viewModelScope.launch(block = action)
    }

    private suspend fun findSessionCreationRecovery(part: SpeakingSessionType): SessionCreationRecovery {
        return try {
            val session = mockTestUseCase.getActiveSpeakingSession()
                ?.takeIf { it.type == part && it.id.isNotBlank() }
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
        pendingResumedPart = part.takeIf(pendingCreations::contains)
        createSessionJob?.cancel()
        questionJob?.cancel()
        answerTimer.stop()
        stopLobbyAudio()
        discardMicTestRecording()
        cancelAnswerRecording()
        _uiState.value = MockTestUiState(
            sessionId = sessionId,
            phase = MockTestPhase.FETCHING,
            questionState = UiRequestState.Loading
        )
        submitJob = viewModelScope.launch {
            if (!pendingAnswer.restore(sessionId)) {
                fetchCurrentQuestion()
                return@launch
            }
            try {
                if (pendingAnswer.checkSubmission()) return@launch
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                Log.w("MockTestVM", "Could not confirm the pending answer", error)
            }
            val status = pendingAnswer.status()
            pendingResumedPart?.let { pendingCreations.clear(it) }
            pendingResumedPart = null
            _uiState.value = MockTestUiState(
                sessionId = sessionId,
                phase = MockTestPhase.SUBMITTING,
                recordingStatus = status
            )
        }
    }

    fun onScreenResumed() {
        screenResumed.value = true
        val state = _uiState.value
        if (submitJob?.isActive != true && (state.phase == MockTestPhase.SUBMITTING || state.answerExpired)) {
            viewModelScope.launch {
                val status = pendingAnswer.status()
                _uiState.compareAndSet(state, state.copy(recordingStatus = status))
            }
        }
        if (isExaminerSpeaking()) {
            val audio = audioPlayer.state.value
            if (!audio.isPlaying && !audio.error && !audio.isComplete) {
                audioPlayer.resume()
            }
        }
        if (submitJob?.isActive != true) answerTimer.resume()
    }

    fun onScreenPaused() {
        screenResumed.value = false
        if (_uiState.value.phase == MockTestPhase.LOBBY) {
            stopVoiceSample()
            stopMicrophoneTest()
        }
        answerTimer.pause()
        if (isExaminerSpeaking()) audioPlayer.pause()
        pauseAnswerRecording()
    }

    private fun isExaminerSpeaking(): Boolean =
        _uiState.value.phase == MockTestPhase.EXAMINER_SPEAKING_INSTRUCTION ||
            _uiState.value.phase == MockTestPhase.EXAMINER_SPEAKING_QUESTION ||
            _uiState.value.replay == QuestionReplay.PLAYING

    suspend fun observeSession(sessionId: String) {
        socket.updates().collectLatest { event ->
            if (_uiState.value.sessionId != sessionId) return@collectLatest
            when (event) {
                is Update.Session -> if (event.id == sessionId && event.status == SpeakingSessionStatus.FAILED) {
                    stopFailedSession()
                }
                Update.Connected -> {
                    if (_uiState.value.phase != MockTestPhase.FETCHING) checkSessionFailure(sessionId)
                }
                Update.Disconnected -> {
                    while (true) {
                        delay(5_000)
                        if (checkSessionFailure(sessionId)) break
                    }
                }
            }
        }
    }

    private suspend fun checkSessionFailure(sessionId: String): Boolean {
        try {
            val session = mockTestUseCase.getSpeakingSession(sessionId)
            currentCoroutineContext().ensureActive()
            if (session.id == _uiState.value.sessionId && session.status == SpeakingSessionStatus.FAILED) {
                stopFailedSession()
                return true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            Log.w("MockTestVM", "Could not refresh mock test status", error)
        }
        return false
    }

    private fun stopFailedSession() {
        _uiState.value.sessionId?.let { pendingAnswers.saveReplay(it, null) }
        questionJob?.cancel()
        submitJob?.cancel()
        answerTimer.stop()
        cancelAnswerRecording()
        audioPlayer.release()
        _uiState.value = MockTestUiState(sessionId = _uiState.value.sessionId, phase = MockTestPhase.FAILED)
    }

    fun fetchCurrentQuestion() {
        val state = _uiState.value
        val sessionId = state.sessionId ?: return
        if (questionJob?.isActive == true || answerTimer.hasRecording || pendingAnswer.hasPending) return
        val loadingNextQuestion = state.submitState == UiRequestState.Success
        answerTimer.stop()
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
                    answerExpired = false,
                )
            }

            try {
                screenResumed.first { it }
                val response = mockTestUseCase.getCurrentQuestion(sessionId)
                ensureActive()
                pendingResumedPart?.let { part ->
                    pendingCreations.clear(part)
                    pendingResumedPart = null
                }
                if (response.isFinished) {
                    val session = mockTestUseCase.getSpeakingSession(sessionId)
                    ensureActive()
                    if (session.status == SpeakingSessionStatus.FAILED) {
                        stopFailedSession()
                        return@launch
                    }
                    if (!session.hasFinishedAnswering) throw AppException.InvalidServerResponse
                    _uiState.update {
                        it.copy(response = response, questionState = UiRequestState.Success)
                    }
                    finishSession(response.instruction)
                    return@launch
                }

                val question = response.question ?: throw AppException.InvalidServerResponse
                val questionAudioUrl = question.audioUrl?.trim()?.takeIf { it.isNotEmpty() } ?: run {
                    _uiState.update {
                        it.copy(
                            errorMessage = context.getString(
                                if (loadingNextQuestion) R.string.mock_test_next_question_audio_failed
                                else R.string.mock_test_question_audio_unavailable
                            ),
                            questionState = UiRequestState.Error(AppException.InvalidServerResponse)
                        )
                    }
                    return@launch
                }

                val replayed = pendingAnswers.wasReplayed(sessionId, question.id)
                _uiState.update {
                    it.copy(
                        response = response,
                        question = question,
                        replay = if (replayed) QuestionReplay.USED else QuestionReplay.AVAILABLE,
                        questionState = UiRequestState.Success,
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

                _uiState.update {
                    it.copy(phase = MockTestPhase.EXAMINER_SPEAKING_QUESTION)
                }
                playAudioAndWait(questionAudioUrl)

                screenResumed.first { it }
                _uiState.update { it.copy(submitState = UiRequestState.Idle) }
                answerTimer.start(question.part)

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                ensureActive()
                answerTimer.stop()
                audioPlayer.release()

                val message = if (loadingNextQuestion) {
                    context.getString(
                        if (isExaminerSpeaking()) R.string.mock_test_next_question_audio_failed
                        else R.string.mock_test_next_question_load_failed
                    )
                } else {
                    errorMessage(exception, R.string.mock_test_question_load_or_play_failed)
                }
                _uiState.update {
                    it.copy(
                        phase = MockTestPhase.FETCHING,
                        errorMessage = message,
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

            try {
                playAudioAndWait(instruction)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                audioPlayer.release()
                Log.w("MockTestVM", "Could not play the closing instruction", error)
            }
        }

        _uiState.update {
            it.copy(
                phase = MockTestPhase.DONE,
                errorMessage = null,
                isRecording = false
            )
        }
    }

    fun replayQuestion() {
        val state = _uiState.value
        val sessionId = state.sessionId ?: return
        val question = state.question ?: return
        val url = question.audioUrl?.trim() ?: return
        if (!screenResumed.value || !state.canReplay || questionJob?.isActive == true) return
        if (!answerTimer.stopForReplay()) return

        _uiState.update { it.copy(replay = QuestionReplay.PLAYING) }
        questionJob = viewModelScope.launch {
            val replay = try {
                playAudioAndWait(url)
                ensureActive()
                pendingAnswers.saveReplay(sessionId, question.id)
                QuestionReplay.USED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                audioPlayer.release()
                QuestionReplay.FAILED
            }
            screenResumed.first { it }
            _uiState.update { it.copy(replay = replay) }
            answerTimer.start(question.part)
        }
    }

    private fun updateAnswerProgress(phase: MockTestPhase, remainingSeconds: Int, elapsedSeconds: Int) {
        val previousPhase = _uiState.value.phase
        _uiState.update {
            it.copy(phase = phase, remainingSeconds = remainingSeconds, elapsedSeconds = elapsedSeconds)
        }
        if (phase == MockTestPhase.USER_SPEAKING && (previousPhase != phase || answerTimer.recordingPaused)) {
            startOrResumeRecording()
        }
    }

    private suspend fun playAudioAndWait(url: String) {
        screenResumed.first { it }
        audioPlayer.play(url)
        try {
            while (true) {
                screenResumed.first { it }
                val completed = withTimeout(120_000L) {
                    combine(audioPlayer.state, screenResumed) { audio, resumed ->
                        when {
                            !resumed -> false
                            audio.url != url || audio.isLoading -> null
                            audio.error -> throw IllegalStateException("Question audio playback failed")
                            audio.isComplete -> true
                            else -> null
                        }
                    }.filterNotNull().first()
                }
                if (completed) return
            }
        } catch (e: TimeoutCancellationException) {
            throw AppException.ServiceTimeout
        }
    }

    fun setNotes(value: String) {
        _uiState.update {
            if (it.answerExpired) it else it.copy(notes = value)
        }
    }

    private fun startOrResumeRecording() {
        if (!screenResumed.value || !answerTimer.canRecord) return
        audioPlayer.release()
        try {
            if (answerTimer.recordingPaused) audioRecorder.resumeRecording() else audioRecorder.startRecording()
            answerTimer.onRecordingStarted()
            _uiState.update { it.copy(isRecording = true, errorMessage = null) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            cancelAnswerRecording()
            _uiState.update {
                it.copy(
                    isRecording = false,
                    errorMessage = errorMessage(error, R.string.mock_test_recording_start_failed)
                )
            }
        }
    }

    fun retryRecording() {
        if (_uiState.value.phase == MockTestPhase.USER_SPEAKING && submitJob?.isActive != true) {
            startOrResumeRecording()
        }
    }

    private fun pauseAnswerRecording() {
        if (!answerTimer.isRecording) return
        try {
            audioRecorder.pauseRecording()
            answerTimer.onRecordingPaused()
            _uiState.update { it.copy(isRecording = false) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            cancelAnswerRecording()
            _uiState.update {
                it.copy(
                    isRecording = false,
                    errorMessage = errorMessage(error, R.string.mock_test_recording_pause_failed)
                )
            }
        }
    }

    private fun cancelAnswerRecording() {
        if (answerTimer.hasRecording) audioRecorder.cancelRecording()
        answerTimer.clearRecording()
    }

    fun stopAndSubmit() {
        val current = _uiState.value
        if (!screenResumed.value || current.phase != MockTestPhase.USER_SPEAKING) return
        if (answerTimer.expired) {
            finishAnswer(timeExpired = true, confirmSubmission = false)
        } else if (current.answerExpired ||
            (!current.isRecording && !answerTimer.recordingPaused && current.recordingStatus.canSubmit)
        ) {
            resubmit()
        } else if (answerTimer.canSubmitEarly) {
            finishAnswer(timeExpired = false, confirmSubmission = false)
        }
    }

    private fun finishAnswer(timeExpired: Boolean, confirmSubmission: Boolean): Unit = launchAnswerAction {
        val state = _uiState.value
        answerTimer.pause()
        val saved = stopAnswerRecording()?.let {
            pendingAnswer.save(state.sessionId, state.question?.id, it)
        } == true
        val status = pendingAnswer.status()
        val saveError = context.getString(
            if (status.canSubmit) R.string.mock_test_replacement_recording_save_failed
            else R.string.practice_recording_save_error
        )
        if (!timeExpired && !saved && !answerTimer.expired) {
            _uiState.update {
                it.copy(isRecording = false, errorMessage = saveError, recordingStatus = status)
            }
            if (screenResumed.value) answerTimer.resume()
            return@launchAnswerAction
        }

        answerTimer.stop()
        if (confirmSubmission || !saved) {
            _uiState.update {
                it.copy(
                    phase = MockTestPhase.USER_SPEAKING,
                    remainingSeconds = 0,
                    isRecording = false,
                    answerExpired = true,
                    recordingStatus = status,
                    errorMessage = saveError.takeIf { !saved && status.canSubmit }
                )
            }
        } else {
            _uiState.update { it.copy(answerExpired = timeExpired) }
            submitAudio(status)
        }
    }

    private fun stopAnswerRecording(): File? {
        if (!answerTimer.hasRecording) return null
        return try {
            audioRecorder.stopRecording()
        } catch (error: Exception) {
            Log.w("MockTestVM", "Could not save the answer recording", error)
            audioRecorder.cancelRecording()
            null
        } finally {
            answerTimer.clearRecording()
        }
    }

    fun resubmit() = launchAnswerAction {
        val status = pendingAnswer.status()
        if (status.canSubmit) submitAudio(status, verifyBeforeSend = true)
        else _uiState.update { it.copy(recordingStatus = status) }
    }

    private suspend fun submitAudio(status: MockTestRecordingStatus, verifyBeforeSend: Boolean = false) {
        if (!pendingAnswer.hasTarget) {
            _uiState.update {
                it.copy(
                    isRecording = false,
                    recordingStatus = status,
                    submitError = context.getString(
                        if (it.sessionId == null) R.string.mock_test_answer_session_unavailable
                        else R.string.mock_test_answer_question_unavailable
                    ),
                    submitState = UiRequestState.Error(AppException.InvalidServerResponse)
                )
            }
            return
        }
        beginSubmission(status)
        if (!pendingAnswer.submit(verifyBeforeSend)) {
            val latestStatus = pendingAnswer.status()
            _uiState.update {
                it.copy(
                    submitState = UiRequestState.Error(AppException.InvalidServerResponse),
                    recordingStatus = latestStatus
                )
            }
        }
    }

    private fun beginSubmission(status: MockTestRecordingStatus) {
        answerTimer.stop()
        _uiState.update {
            it.copy(
                phase = MockTestPhase.SUBMITTING,
                isRecording = false,
                recordingStatus = status,
                submitError = null,
                errorMessage = null,
                submitState = UiRequestState.Loading
            )
        }
    }

    private fun launchAnswerAction(action: suspend () -> Unit) {
        if (submitJob?.isActive == true || _uiState.value.submitState == UiRequestState.Loading) return
        submitJob = viewModelScope.launch {
            try {
                action()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                ensureActive()
                val status = pendingAnswer.status()
                _uiState.update {
                    it.copy(
                        phase = MockTestPhase.SUBMITTING,
                        isRecording = false,
                        submitError = if (exception is AppException.RecordingRejected) null
                            else errorMessage(exception, R.string.mock_test_answer_submit_failed),
                        submitState = UiRequestState.Error(exception as? AppException ?: AppException.Unknow),
                        recordingStatus = status
                    )
                }
            }
        }
    }

    private fun completeAnswerSubmission() {
        _uiState.value.sessionId?.let { pendingAnswers.saveReplay(it, null) }
        _uiState.update {
            it.copy(
                recordingStatus = MockTestRecordingStatus.UNAVAILABLE,
                submitError = null,
                submitState = UiRequestState.Success
            )
        }
        fetchCurrentQuestion()
    }

    fun recordAgain() {
        val state = _uiState.value
        if (!screenResumed.value || state.phase != MockTestPhase.SUBMITTING) return
        val rejected = state.submitState.recordingRejection != null
        if (!rejected && (state.answerExpired || !pendingAnswer.hasTarget)) return
        val question = state.question
        if (question == null) {
            if (rejected) fetchCurrentQuestion()
            return
        }

        launchAnswerAction {
            if (!rejected) {
                beginSubmission(state.recordingStatus)
                if (pendingAnswer.recoverSubmittedAnswer()) return@launchAnswerAction
                screenResumed.first { it }
            }
            _uiState.update {
                it.copy(submitState = UiRequestState.Idle, answerExpired = false, submitError = null)
            }
            answerTimer.start(question.part, includePreparationAndTransition = false)
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun dismissSubmitError() {
        _uiState.update { it.copy(submitError = null) }
    }

    fun dismissInsufficientBalance() {
        _uiState.update { if (it.insufficientBalance) it.copy(createSessionState = UiRequestState.Idle) else it }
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
        stopVoiceSample()
        stopMicrophoneTest()
        audioPlayer.release()
    }

    private fun stopMicrophoneTest() {
        if (!_lobbyState.value.isMicTesting) return
        micTestJob?.cancel()
        audioRecorder.cancelRecording()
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

    private fun errorMessage(error: Exception, @StringRes fallbackRes: Int): String {
        val appError = when (error) {
            is AppException -> error
            is SecurityException -> AppException.PermissionDenied
            else -> null
        }
        if (appError != null) return context.getString(ErrorMessageProvider.get(appError))
        val fallback = context.getString(fallbackRes)
        Log.e("MockTestVM", fallback, error)
        return fallback
    }

    fun stopWork(isChangingConfigurations: Boolean = false) {
        val state = _uiState.value
        if (isChangingConfigurations &&
            (state.createSessionState == UiRequestState.Loading || state.sessionId != null)
        ) return
        voiceJob?.cancel()
        createSessionJob?.cancel()
        questionJob?.cancel()
        submitJob?.cancel()
        answerTimer.stop()
        stopLobbyAudio()
        if (!isChangingConfigurations) discardMicTestRecording()
        cancelAnswerRecording()
        _lobbyState.update { it.copy(isLoadingVoices = false) }
        _uiState.update {
            it.copy(
                phase = if (it.sessionId != null && it.phase != MockTestPhase.DONE &&
                    it.phase != MockTestPhase.FAILED && it.phase != MockTestPhase.SUBMITTING)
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
