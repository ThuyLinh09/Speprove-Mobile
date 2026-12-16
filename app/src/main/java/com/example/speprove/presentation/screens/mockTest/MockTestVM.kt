package com.example.speprove.presentation.screens.mockTest

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.local.PendingMockTestAnswers
import com.example.speprove.data.local.PendingMockTestCreations
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.domain.params.mockTest.CreateNewSessionParams
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import javax.inject.Inject

private const val PREP_SECONDS = 60
private const val TRANSITION_SECONDS = 3
internal const val MIN_MOCK_TEST_RECORDING_SECONDS = 10
internal const val MOCK_TEST_MIC_TEST_SECONDS = 5

private data class AnswerTiming(
    val preparationEndsAt: Long,
    val speakingStartsAt: Long,
    val speakingEndsAt: Long,
)

@HiltViewModel
class MockTestVM @Inject constructor(
    private val mockTestUseCase: MockTestUseCase,
    private val voiceUseCase: VoiceUseCase,
    private val audioPlayer: AudioPlayer,
    private val audioRecorder: AudioRecorder,
    private val pendingCreations: PendingMockTestCreations,
    private val pendingAnswers: PendingMockTestAnswers,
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
    private var restoredQuestionId: String? = null
    private var lastSessionType: SpeakingSessionType? = null
    private var sampleJob: Job? = null
    private var timerJob: Job? = null
    private var answerTiming: AnswerTiming? = null
    private var recordingStartedAt: Long? = null
    private var recordedMillis = 0L
    private var recordingPaused = false
    private val screenResumed = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            audioPlayer.state.collect { state ->
                if (!state.error || state.url == null || state != audioPlayer.state.value ||
                    _uiState.value.phase != MockTestPhase.LOBBY
                ) return@collect

                if (state.url == _lobbyState.value.recordedAudio?.absolutePath) {
                    reportLobbyDeviceError(LobbyDeviceAction.PLAY_RECORDING, "Không thể phát âm thanh. Vui lòng thử lại.")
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
        stopVoiceSample()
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
        pendingResumedPart = part.takeIf(pendingCreations::contains)
        createSessionJob?.cancel()
        questionJob?.cancel()
        timerJob?.cancel()
        stopLobbyAudio()
        discardMicTestRecording()
        cancelAnswerRecording()
        answerTiming = null
        val pendingAnswer = pendingAnswers.load(sessionId)
        restoredQuestionId = pendingAnswer?.questionId
        if (pendingAnswer == null) {
            _uiState.value = MockTestUiState(sessionId = sessionId, phase = MockTestPhase.FETCHING)
            fetchCurrentQuestion()
        } else {
            pendingResumedPart?.let { pendingCreations.clear(it) }
            pendingResumedPart = null
            _uiState.value = MockTestUiState(
                sessionId = sessionId,
                phase = MockTestPhase.SUBMITTING,
                pendingAudio = pendingAnswer.audioFile,
                uploadedAudioFileId = pendingAnswer.uploadedAudioFileId,
                uploadedAudioIdSaved = pendingAnswer.uploadedAudioFileId != null
            ).withRecordingStatus()
        }
    }

    fun onScreenResumed() {
        screenResumed.value = true
        _uiState.update {
            if (it.phase == MockTestPhase.SUBMITTING || it.answerExpired) it.withRecordingStatus() else it
        }
        if (isExaminerSpeaking()) {
            val audio = audioPlayer.state.value
            if (!audio.isPlaying && !audio.error && !audio.isComplete) {
                audioPlayer.resume()
            }
        }
        if (updateAnswerProgress(confirmIfExpired = true)) startAnswerTimer()
    }

    fun onScreenPaused() {
        screenResumed.value = false
        if (_uiState.value.phase == MockTestPhase.LOBBY) {
            stopVoiceSample()
            stopMicrophoneTest()
        }
        timerJob?.cancel()
        if (isExaminerSpeaking()) audioPlayer.pause()
        pauseAnswerRecording()
    }

    private fun isExaminerSpeaking(): Boolean =
        _uiState.value.phase == MockTestPhase.EXAMINER_SPEAKING_INSTRUCTION ||
            _uiState.value.phase == MockTestPhase.EXAMINER_SPEAKING_QUESTION

    fun fetchCurrentQuestion() {
        fetchCurrentQuestion(null)
    }

    private fun fetchCurrentQuestion(knownResponse: SpeakingSessionQuestion?) {
        val state = _uiState.value
        val sessionId = state.sessionId ?: return
        if (questionJob?.isActive == true || recordingStartedAt != null ||
            recordingPaused || state.pendingAudio != null
        ) return
        val loadingNextQuestion = state.submitState == UiRequestState.Success
        timerJob?.cancel()
        answerTiming = null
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
                val response = knownResponse ?: mockTestUseCase.getCurrentQuestion(sessionId)
                ensureActive()
                pendingResumedPart?.let { part ->
                    pendingCreations.clear(part)
                    pendingResumedPart = null
                }
                if (response.isFinished) {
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

                _uiState.update {
                    it.copy(
                        response = response,
                        question = question,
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
                startAnswerTiming(question.part, includePreparationAndTransition = true)

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                ensureActive()
                timerJob?.cancel()
                audioPlayer.release()

                val message = if (loadingNextQuestion) {
                    context.getString(
                        if (isExaminerSpeaking()) R.string.mock_test_next_question_audio_failed
                        else R.string.mock_test_next_question_load_failed
                    )
                } else {
                    errorMessage(exception, "Không thể tải hoặc phát câu hỏi. Vui lòng thử lại.")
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

    private fun startAnswerTiming(part: Int, includePreparationAndTransition: Boolean) {
        val now = SystemClock.elapsedRealtime()
        val preparationSeconds = if (includePreparationAndTransition && part == 2) PREP_SECONDS else 0
        val transitionSeconds = if (includePreparationAndTransition) TRANSITION_SECONDS else 0
        val preparationEndsAt = now + preparationSeconds * 1_000L
        val speakingStartsAt = preparationEndsAt + transitionSeconds * 1_000L
        val speakingSeconds = when (part) {
            1 -> 30
            2 -> 120
            else -> 45
        }
        answerTiming = AnswerTiming(preparationEndsAt, speakingStartsAt, speakingStartsAt + speakingSeconds * 1_000L)
        startAnswerTimer()
    }

    private fun startAnswerTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (updateAnswerProgress()) delay(250)
        }
    }

    private fun updateAnswerProgress(confirmIfExpired: Boolean = false): Boolean {
        val timing = answerTiming ?: return false
        if (!screenResumed.value) return false

        // These deadlines stay fixed even when the UI and microphone are paused.
        val now = SystemClock.elapsedRealtime()
        if (now >= timing.speakingEndsAt) {
            finishAnswer(timeExpired = true, confirmSubmission = confirmIfExpired)
            return false
        }

        val (phase, deadline) = when {
            now < timing.preparationEndsAt -> MockTestPhase.PREP to timing.preparationEndsAt
            now < timing.speakingStartsAt -> MockTestPhase.TRANSITION to timing.speakingStartsAt
            else -> MockTestPhase.USER_SPEAKING to timing.speakingEndsAt
        }
        val previousPhase = _uiState.value.phase
        _uiState.update {
            it.copy(
                phase = phase,
                remainingSeconds = ((deadline - now + 999) / 1_000).toInt(),
                elapsedSeconds = recordedSeconds(now)
            )
        }
        if (phase == MockTestPhase.USER_SPEAKING &&
            (previousPhase != phase || recordingPaused)
        ) {
            startOrResumeRecording()
        }
        return true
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
        val timing = answerTiming ?: return
        if (!screenResumed.value || recordingStartedAt != null ||
            SystemClock.elapsedRealtime() >= timing.speakingEndsAt
        ) return
        audioPlayer.release()
        try {
            if (recordingPaused) audioRecorder.resumeRecording() else audioRecorder.startRecording()
            recordingStartedAt = SystemClock.elapsedRealtime()
            recordingPaused = false
            _uiState.update { it.copy(isRecording = true, errorMessage = null) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            cancelAnswerRecording()
            _uiState.update {
                it.copy(
                    isRecording = false,
                    errorMessage = errorMessage(error, "Không thể bắt đầu ghi âm. Hãy kiểm tra quyền microphone.")
                )
            }
        }
    }

    fun retryRecording() {
        if (_uiState.value.phase == MockTestPhase.USER_SPEAKING) startOrResumeRecording()
    }

    private fun pauseAnswerRecording() {
        val startedAt = recordingStartedAt ?: return
        try {
            audioRecorder.pauseRecording()
            recordedMillis += SystemClock.elapsedRealtime() - startedAt
            recordingStartedAt = null
            recordingPaused = true
            _uiState.update { it.copy(isRecording = false) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            cancelAnswerRecording()
            _uiState.update {
                it.copy(
                    isRecording = false,
                    errorMessage = errorMessage(error, "Không thể tạm dừng ghi âm. Vui lòng ghi âm lại.")
                )
            }
        }
    }

    private fun cancelAnswerRecording() {
        if (recordingStartedAt != null || recordingPaused) audioRecorder.cancelRecording()
        recordingStartedAt = null
        recordedMillis = 0L
        recordingPaused = false
    }

    private fun recordedSeconds(now: Long): Int {
        val currentRecordingMillis = recordingStartedAt?.let { now - it } ?: 0L
        return ((recordedMillis + currentRecordingMillis) / 1_000).toInt()
    }

    fun stopAndSubmit() {
        val current = _uiState.value
        if (!screenResumed.value || current.phase != MockTestPhase.USER_SPEAKING) return
        val now = SystemClock.elapsedRealtime()
        val timing = answerTiming
        if (timing != null && now >= timing.speakingEndsAt) {
            finishAnswer(timeExpired = true, confirmSubmission = false)
        } else if (current.answerExpired ||
            (!current.isRecording && !recordingPaused && current.recordingStatus.canSubmit)
        ) {
            resubmit()
        } else if (recordingStartedAt != null && recordedSeconds(now) >= MIN_MOCK_TEST_RECORDING_SECONDS) {
            finishAnswer(timeExpired = false, confirmSubmission = false)
        }
    }

    private fun finishAnswer(timeExpired: Boolean, confirmSubmission: Boolean) {
        val previous = _uiState.value.withRecordingStatus()
        val hasPreviousRecording = previous.recordingStatus.canSubmit
        val newAudio = stopAnswerRecording()?.let { savePendingAnswer(it, keepPrevious = hasPreviousRecording) }
        val saveError = context.getString(
            if (hasPreviousRecording) R.string.mock_test_replacement_recording_save_failed
            else R.string.practice_recording_save_error
        )
        if (!timeExpired && newAudio == null) {
            _uiState.update {
                it.copy(isRecording = false, errorMessage = saveError).withRecordingStatus()
            }
            return
        }

        timerJob?.cancel()
        answerTiming = null
        if (newAudio != null) {
            _uiState.update {
                it.copy(
                    answerExpired = timeExpired,
                    pendingAudio = newAudio,
                    uploadedAudioFileId = null,
                    uploadedAudioIdSaved = false
                ).withRecordingStatus()
            }
            previous.pendingAudio?.takeUnless { it == newAudio }?.let {
                pendingAnswers.discard(previous.sessionId, it)
            }
            val sessionId = previous.sessionId
            val questionId = previous.question?.id
            if (sessionId != null && questionId != null && pendingAnswers.isStored(sessionId, newAudio)) {
                pendingAnswers.discardQuestions(sessionId, setOf(questionId), keepAudio = newAudio)
            }
        }
        if (confirmSubmission || newAudio == null) {
            _uiState.update {
                it.copy(
                    phase = MockTestPhase.USER_SPEAKING,
                    remainingSeconds = 0,
                    isRecording = false,
                    answerExpired = true,
                    errorMessage = saveError.takeIf { newAudio == null && hasPreviousRecording }
                ).withRecordingStatus()
            }
        } else {
            submitAudio(newAudio)
        }
    }

    private fun savePendingAnswer(audio: File, keepPrevious: Boolean): File? {
        val state = _uiState.value
        val sessionId = state.sessionId
        val questionId = state.question?.id
        if (sessionId != null && questionId != null) {
            try {
                return pendingAnswers.save(sessionId, questionId, audio)
            } catch (error: IOException) {
                Log.w("MockTestVM", "Could not keep the recording for a later session", error)
            }
        }
        // A failed replacement must not demote a previously usable answer to a temporary file.
        if (!keepPrevious) return audio
        audio.delete()
        return null
    }

    private fun stopAnswerRecording(): File? {
        if (recordingStartedAt == null && !recordingPaused) return null
        val file = try {
            audioRecorder.stopRecording()
        } catch (error: Exception) {
            Log.w("MockTestVM", "Could not save the answer recording", error)
            audioRecorder.cancelRecording()
            null
        } finally {
            recordingStartedAt = null
            recordedMillis = 0L
            recordingPaused = false
        }
        if (file == null || !file.isUsableRecording()) {
            file?.delete()
            return null
        }
        return file
    }

    fun resubmit() {
        val state = _uiState.updateAndGet { it.withRecordingStatus() }
        if (!state.recordingStatus.canSubmit) return
        val audioFile = state.pendingAudio ?: return
        submitAudio(audioFile, verifyBeforeSend = true)
    }

    private fun MockTestUiState.withRecordingStatus(): MockTestUiState {
        val audioFile = pendingAudio
        val hasLocalFile = audioFile?.isUsableRecording() == true
        val hasUploadedId = !uploadedAudioFileId.isNullOrBlank()
        val status = when {
            hasLocalFile && sessionId != null && pendingAnswers.isStored(sessionId, audioFile) ->
                MockTestRecordingStatus.SAVED
            hasUploadedId && uploadedAudioIdSaved -> MockTestRecordingStatus.UPLOADED_AND_SAVED
            hasLocalFile -> MockTestRecordingStatus.TEMPORARY
            hasUploadedId -> MockTestRecordingStatus.UPLOADED
            else -> MockTestRecordingStatus.UNAVAILABLE
        }
        return copy(recordingStatus = status)
    }

    private fun File.isUsableRecording(): Boolean = isFile && canRead() && length() > 0L

    private fun submitAudio(audioFile: File, verifyBeforeSend: Boolean = false) {
        val state = _uiState.value
        val sessionId = state.sessionId ?: run {
            _uiState.update {
                it.copy(
                    submitError = context.getString(R.string.mock_test_answer_session_unavailable),
                    submitState = UiRequestState.Error(AppException.InvalidServerResponse)
                )
            }
            return
        }
        val questionId = (state.question?.id ?: restoredQuestionId) ?: run {
            _uiState.update {
                it.copy(
                    submitError = context.getString(R.string.mock_test_answer_question_unavailable),
                    submitState = UiRequestState.Error(AppException.InvalidServerResponse)
                )
            }
            return
        }
        launchAnswerAction(audioFile) {
            if (verifyBeforeSend && recoverSubmittedAnswer(sessionId, questionId, audioFile)) return@launchAnswerAction

            val pending = _uiState.value
            val audioFileId = pending.uploadedAudioFileId ?: run {
                if (!audioFile.isUsableRecording()) {
                    _uiState.update {
                        it.copy(submitState = UiRequestState.Error(AppException.InvalidServerResponse))
                            .withRecordingStatus()
                    }
                    return@launchAnswerAction
                }
                mockTestUseCase.uploadAnswerAudio(audioFile)
                    .takeIf { it.isNotBlank() } ?: throw AppException.InvalidServerResponse
            }
            val uploadIdSaved = pending.uploadedAudioIdSaved || try {
                pendingAnswers.saveUploadedId(sessionId, questionId, audioFile, audioFileId)
                true
            } catch (error: IOException) {
                Log.w("MockTestVM", "Could not keep the uploaded audio ID", error)
                false
            }
            ensureActive()
            _uiState.update {
                it.copy(uploadedAudioFileId = audioFileId, uploadedAudioIdSaved = uploadIdSaved).withRecordingStatus()
            }

            try {
                mockTestUseCase.submitAnswer(
                    speakingSessionId = sessionId,
                    forecastQuestionId = questionId,
                    audioFileId = audioFileId
                )
            } catch (conflict: AppException.Conflict) {
                if (!hasSubmittedAnswer(sessionId, questionId)) throw conflict
            }
            ensureActive()
            completeAnswerSubmission(audioFile)
        }
    }

    private fun launchAnswerAction(audioFile: File, action: suspend CoroutineScope.() -> Unit) {
        if (submitJob?.isActive == true || _uiState.value.submitState == UiRequestState.Loading) return
        timerJob?.cancel()
        answerTiming = null
        _uiState.update {
            it.copy(
                phase = MockTestPhase.SUBMITTING,
                isRecording = false,
                pendingAudio = audioFile,
                submitError = null,
                errorMessage = null,
                submitState = UiRequestState.Loading
            ).withRecordingStatus()
        }
        submitJob = viewModelScope.launch {
            try {
                action()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                ensureActive()
                _uiState.update {
                    it.copy(
                        phase = MockTestPhase.SUBMITTING,
                        submitError = errorMessage(
                            exception,
                            context.getString(R.string.mock_test_answer_submit_failed)
                        ),
                        submitState = UiRequestState.Error(exception as? AppException ?: AppException.Unknow)
                    ).withRecordingStatus()
                }
            }
        }
    }

    private suspend fun recoverSubmittedAnswer(
        sessionId: String,
        questionId: String,
        audioFile: File
    ): Boolean {
        if (hasSubmittedAnswer(sessionId, questionId)) {
            completeAnswerSubmission(audioFile)
            return true
        }

        // The answer may have been accepted after the session details were read.
        val response = mockTestUseCase.getCurrentQuestion(sessionId)
        currentCoroutineContext().ensureActive()
        if (!response.isFinished) {
            val currentQuestionId = response.question?.id
                ?.takeIf { it.isNotBlank() } ?: throw AppException.InvalidServerResponse
            if (currentQuestionId == questionId) return false
        }

        completeAnswerSubmission(audioFile, response)
        return true
    }

    private suspend fun hasSubmittedAnswer(sessionId: String, questionId: String): Boolean {
        val session = mockTestUseCase.getSpeakingSession(sessionId)
        currentCoroutineContext().ensureActive()
        return session.id == sessionId && session.attempts.any { it.forecastQuestionId == questionId }
    }

    private fun completeAnswerSubmission(audioFile: File, response: SpeakingSessionQuestion? = null) {
        val state = _uiState.value
        val sessionId = state.sessionId
        val questionId = state.question?.id ?: restoredQuestionId
        pendingAnswers.discard(sessionId, audioFile)
        if (sessionId != null && questionId != null) {
            pendingAnswers.discardQuestions(sessionId, setOf(questionId))
        }
        restoredQuestionId = null
        _uiState.update {
            it.copy(
                pendingAudio = null,
                uploadedAudioFileId = null,
                uploadedAudioIdSaved = false,
                recordingStatus = MockTestRecordingStatus.UNAVAILABLE,
                submitError = null,
                submitState = UiRequestState.Success
            )
        }
        fetchCurrentQuestion(response)
    }

    fun recordAgain() {
        val state = _uiState.value
        val question = state.question ?: return
        val sessionId = state.sessionId ?: return
        val audioFile = state.pendingAudio ?: return
        if (!screenResumed.value || state.phase != MockTestPhase.SUBMITTING || state.answerExpired) return

        launchAnswerAction(audioFile) {
            if (recoverSubmittedAnswer(sessionId, question.id, audioFile)) return@launchAnswerAction
            screenResumed.first { it }
            _uiState.update {
                it.copy(submitState = UiRequestState.Idle)
            }
            startAnswerTiming(question.part, includePreparationAndTransition = false)
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun dismissSubmitError() {
        _uiState.update { it.copy(submitError = null) }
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
            (state.createSessionState == UiRequestState.Loading || state.sessionId != null)
        ) return
        voiceJob?.cancel()
        createSessionJob?.cancel()
        questionJob?.cancel()
        submitJob?.cancel()
        timerJob?.cancel()
        stopLobbyAudio()
        if (!isChangingConfigurations) discardMicTestRecording()
        answerTiming = null
        cancelAnswerRecording()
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
