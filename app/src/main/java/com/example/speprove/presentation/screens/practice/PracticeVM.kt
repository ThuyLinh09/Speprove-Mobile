package com.example.speprove.presentation.screens.practice

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.audio.RecordingPlayback
import com.example.speprove.data.audio.isUsableRecording
import com.example.speprove.data.audio.seekRecording
import com.example.speprove.data.audio.toggleRecording
import com.example.speprove.data.local.PracticeBookmark
import com.example.speprove.data.local.PracticeProgressStore
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.CreditUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.domain.useCases.VocabularySuggestionsUseCase
import com.example.speprove.presentation.common.UiEvent
import com.example.speprove.presentation.common.PricingStateHolder
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.recordingRejection
import com.example.speprove.presentation.common.config.MIN_RECORDING_SECONDS
import com.example.speprove.presentation.common.config.speakingTimeSeconds
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.io.File

@HiltViewModel
class PracticeVM @Inject constructor(
    private val questionUseCase: QuestionUseCase,
    private val audioPlayer: AudioPlayer,
    private val audioRecorder: AudioRecorder,
    private val attemptUseCase: AttemptUseCase,
    private val voiceUseCase: VoiceUseCase,
    private val vocabularySuggestionsUseCase: VocabularySuggestionsUseCase,
    private val progress: PracticeProgressStore,
    private val credits: CreditUseCase
): ViewModel() {
    val pricing = PricingStateHolder(viewModelScope, credits)
    private val _uiState = MutableStateFlow(PracticeUiState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    internal val questionPager: PracticeQuestionPager = PracticeQuestionPager(
        scope = viewModelScope,
        questionUseCase = questionUseCase,
        onReset = {
            detailCache.clear()
            clearQuestionSelection()
        },
        onResume = ::openQuestion
    )

    val audioPlayerState = audioPlayer.state

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private val detailCache = linkedMapOf<String, PracticeQuestionDetail>()
    private var detailJob: Job? = null
    private var requestedId: String? = null
    private var followUpParentId: String? = null
    private var lastChildId: String? = null
    private var followUpJob: Job? = null
    private var questionAudioJob: Job? = null
    private var balanceCheckJob: Job? = null
    private var recordingStartedAt: Long? = null
    private var recordingTimer: Job? = null
    private val recordingActive: Boolean get() = recordingStartedAt != null
    internal var remembersQuestion = true
    private var screenActive = false
    private var guest = false
    private var submitJob: Job? = null
    private var uploadedRecording: UploadedRecording? = null
    private var suggestionListJob: Job? = null
    private val suggestionAudioJobs = mutableMapOf<String, Job>()

    private data class UploadedRecording(val file: File, val audioFileId: String)

    private fun currentQuestion(): Question? = _uiState.value.selectedQuestion

    private fun resetQuestionState() {
        cancelBalanceCheck()
        detailJob?.cancel()
        followUpJob?.cancel()
        followUpJob = null
        cancelActiveRecording()
        cancelSubmission()
        uploadedRecording = null
        cancelAudioRequests()
        audioPlayer.release()
    }

    private fun cancelAudioRequests() {
        questionAudioJob?.cancel()
        suggestionListJob?.cancel()
        suggestionAudioJobs.values.forEach { it.cancel() }
        suggestionAudioJobs.clear()
    }

    fun checkRecording(): Boolean {
        if (isSubmissionBusy()) return false

        if (recordingActive) {
            viewModelScope.launch {
                _uiEvent.emit(
                    UiEvent.ShowMessage(
                        "Please stop recording first."
                    )
                )
            }

            return false
        }

        return true
    }
    fun selectQuestion(question: Question) = openQuestion(question.id)

    fun canChangeQuestion(): Boolean = checkRecording() && _uiState.value.recordedAudio == null

    fun closeQuestion() {
        if (canChangeQuestion()) clearQuestionSelection()
    }

    private fun clearQuestionSelection() {
        resetQuestionState()
        requestedId = null
        followUpParentId = null
        lastChildId = null
        _uiState.update { PracticeUiState(isQuestionVisible = it.isQuestionVisible) }
    }

    fun retryQuestion() {
        requestedId?.let(::openQuestion)
    }

    fun openQuestion(id: String) {
        if (!canChangeQuestion() || currentQuestion()?.id == id) return
        if (requestedId == id && _uiState.value.detailState == UiRequestState.Loading) return
        val previousChildren = _uiState.value.followUps
        resetQuestionState()
        requestedId = id
        _uiState.update {
            PracticeUiState(
                detailState = UiRequestState.Loading,
                followUps = previousChildren,
                isQuestionVisible = it.isQuestionVisible
            )
        }
        detailJob = viewModelScope.launch {
            val detail = try {
                val result = detailCache[id] ?: questionUseCase.getPracticeQuestionDetail(id)
                ensureActive()
                if (result.forecastId != questionPager.forecastId) throw AppException.NotFound
                result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                if (e == AppException.NotFound) progress.forgetIfMissing(id)
                _uiState.update { it.copy(detailState = UiRequestState.Error(e as? AppException ?: AppException.Unknow)) }
                return@launch
            }
            detailCache[id] = detail
            if (detailCache.size > 20) detailCache.remove(detailCache.keys.first())

            val question = detail.question
            val parentId = when (question.part) {
                2 -> question.questionId
                3 -> detail.parent?.questionId
                else -> null
            }
            val children = when {
                parentId == null -> null
                parentId == followUpParentId && previousChildren != null -> previousChildren
                else -> questionPager.cachedFollowUps(parentId)
            }
            if (parentId != followUpParentId) lastChildId = null
            followUpParentId = parentId
            if (question.part == 3) lastChildId = id
            _uiState.update {
                it.copy(
                    detail = detail,
                    detailState = UiRequestState.Success,
                    followUps = children ?: question.childPart3
                )
            }
            if (remembersQuestion) progress.save(PracticeBookmark(detail.forecastId, id, question.part, question.content))
            loadQuestionAudio()
            if (question.part == 3) {
                if (children == null) loadPart3()
            } else {
                questionPager.ensureList(detail)
            }
        }
    }

    private fun loadQuestionAudio() {
        val questionId = currentQuestion()?.questionId ?: return
        if (questionAudioJob?.isActive == true) return
        _uiState.update {
            it.copy(audioUrl = null, questionAudioState = UiRequestState.Loading)
        }
        questionAudioJob = viewModelScope.launch {
            try {
                val audioUrl = questionUseCase.getAudioQuestion(questionId, voiceUseCase.getPreferredVoiceId())
                ensureActive()
                _uiState.update {
                    it.copy(
                        audioUrl = audioUrl,
                        questionAudioState = UiRequestState.Success
                    )
                }
                playQuestion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                ensureActive()
                _uiState.update { it.copy(questionAudioState = UiRequestState.Error(e)) }
            } catch (e: Exception) {
                ensureActive()
                Log.e("PracticeVM", "Question audio request failed", e)
                _uiState.update {
                    it.copy(questionAudioState = UiRequestState.Error(AppException.Unknow))
                }
            }
        }
    }
    fun toggleQuestionVisibility() {
        _uiState.update {
            it.copy(
                isQuestionVisible = !it.isQuestionVisible
            )
        }
    }
    fun playQuestion() {
        val state = _uiState.value
        if (!screenActive || state.showSuggestionDialog || state.checkingBalance || recordingActive ||
            state.recordedAudio != null || isSubmissionBusy()
        ) {
            return
        }
        val audioUrl = state.audioUrl
        if (audioUrl == null) {
            loadQuestionAudio()
            return
        }
        try {
            audioPlayer.play(path = audioUrl)
            _uiState.update {
                it.copy(
                    audioState = AudioState.PLAYING_QUESTION,
                    questionAudioState = UiRequestState.Success
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("PracticeVM", "Question audio playback failed", e)
            audioPlayer.release()
            _uiState.update {
                it.copy(
                    audioState = AudioState.IDLE,
                    questionAudioState = UiRequestState.Error(AppException.Unknow)
                )
            }
        }
    }

    fun toggleRecordedAudio() {
        if (!screenActive || recordingActive || isSubmissionBusy()) return
        val file = playableRecording() ?: return
        try {
            when (audioPlayer.toggleRecording(file)) {
                RecordingPlayback.LOADING -> return
                RecordingPlayback.PAUSED -> _uiState.update { it.copy(audioState = AudioState.PAUSED_RECORD) }
                RecordingPlayback.STARTED, RecordingPlayback.RESUMED ->
                    _uiState.update { it.copy(audioState = AudioState.PLAYING_RECORD, recordedPlaybackError = null) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordedPlaybackFailed(e)
        }
    }

    fun seekRecordedAudio(position: Int) {
        if (!screenActive || recordingActive || isSubmissionBusy()) return
        try {
            audioPlayer.seekRecording(_uiState.value.recordedAudio, position)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordedPlaybackFailed(e)
        }
    }

    private fun playableRecording(): File? {
        val file = _uiState.value.recordedAudio
        if (file == null || !file.isUsableRecording()) {
            audioPlayer.release()
            _uiState.update {
                it.copy(audioState = AudioState.IDLE, recordedPlaybackError = R.string.practice_recording_unavailable)
            }
            return null
        }
        return file
    }

    private fun recordedPlaybackFailed(error: Exception) {
        Log.e("PracticeVM", "Recorded audio playback failed", error)
        audioPlayer.release()
        _uiState.update {
            it.copy(audioState = AudioState.IDLE, recordedPlaybackError = R.string.practice_recording_playback_error)
        }
    }

    override fun onCleared() {
        onScreenStopped()
        cancelSubmission()
        _uiState.value.recordedAudio?.delete()
        uploadedRecording = null
        super.onCleared()
    }

    fun startRecording(expectedQuestionId: String? = null) {
        val question = currentQuestion() ?: return
        if (expectedQuestionId != null && question.id != expectedQuestionId) return
        if (guest || !screenActive || !canStartRecording()) return
        val cost = pricing.state.value.prices?.practice?.get(question.part) ?: return
        _uiState.update { it.copy(balanceCheckState = UiRequestState.Loading, recordingError = null) }
        balanceCheckJob = viewModelScope.launch {
            try {
                credits.requireSufficientBalance(cost)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = e as? AppException ?: AppException.Unknow
                _uiState.update { it.copy(balanceCheckState = UiRequestState.Error(error)) }
                return@launch
            }
            ensureActive()
            _uiState.update { it.copy(balanceCheckState = UiRequestState.Idle) }
            if (screenActive && currentQuestion()?.id == question.id && canStartRecording()) {
                beginRecording(question.part)
            }
        }
    }

    fun cancelBalanceCheck() {
        balanceCheckJob?.cancel()
        balanceCheckJob = null
        _uiState.update { if (it.checkingBalance) it.copy(balanceCheckState = UiRequestState.Idle) else it }
    }

    private fun beginRecording(part: Int) {
        try {
            audioPlayer.release()
            audioRecorder.startRecording()
            startRecordingTimer(part)
            _uiState.update {
                it.copy(
                    audioState = AudioState.RECORDING,
                    recordingElapsedSeconds = 0,
                    showSuggestionDialog = false,
                    recordingError = null,
                    recordedPlaybackError = null,
                    submitAudioState = UiRequestState.Idle,
                    submitValidationError = null,
                    submittedQuestionId = null
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            onMicrophonePermissionDenied()
        } catch (e: Exception) {
            Log.e("PracticeVM", "Failed to start recording", e)
            _uiState.update {
                it.copy(audioState = AudioState.IDLE, recordingError = R.string.practice_recording_start_error)
            }
        }
    }

    fun canStartRecording(): Boolean {
        val state = _uiState.value
        return !recordingActive && !isSubmissionBusy() && !state.checkingBalance &&
            !state.showSuggestionDialog && state.detailState == UiRequestState.Success &&
            state.selectedQuestion?.id?.isNotBlank() == true && state.recordedAudio == null
    }

    private fun startRecordingTimer(part: Int) {
        val startedAt = SystemClock.elapsedRealtime()
        val limitMillis = speakingTimeSeconds(part) * 1_000L
        recordingStartedAt = startedAt
        recordingTimer = viewModelScope.launch {
            while (true) {
                val elapsed = SystemClock.elapsedRealtime() - startedAt
                if (elapsed >= limitMillis) {
                    stopRecording()
                    return@launch
                }
                _uiState.update { it.copy(recordingElapsedSeconds = (elapsed / 1_000).toInt()) }
                delay(1_000L - elapsed % 1_000L)
            }
        }
    }

    private fun clearRecordingTimer() {
        recordingTimer?.cancel()
        recordingTimer = null
        recordingStartedAt = null
    }

    private fun hasMinimumRecordingTime(): Boolean {
        val startedAt = recordingStartedAt ?: return false
        return SystemClock.elapsedRealtime() - startedAt >= MIN_RECORDING_SECONDS * 1_000L
    }

    fun stopRecording() {
        if (!hasMinimumRecordingTime()) return
        clearRecordingTimer()
        try {
            val file = audioRecorder.stopRecording()
            if (file == null || !file.isUsableRecording()) {
                file?.delete()
                _uiState.update {
                    it.copy(
                        audioState = AudioState.IDLE,
                        recordedAudio = null,
                        recordingError = R.string.practice_recording_save_error
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        audioState = AudioState.IDLE,
                        recordedAudio = file,
                        recordingError = null,
                        recordedPlaybackError = null
                    )
                }
            }
        } catch (e: CancellationException) {
            _uiState.update { it.copy(audioState = AudioState.IDLE) }
            throw e
        } catch (e: Exception) {
            Log.e("PracticeVM", "Failed to save recording", e)
            _uiState.update {
                it.copy(
                    audioState = AudioState.IDLE,
                    recordedAudio = null,
                    recordingError = R.string.practice_recording_save_error
                )
            }
        }
    }

    fun onMicrophonePermissionDenied() {
        if (recordingActive) return
        _uiState.update {
            it.copy(audioState = AudioState.IDLE, recordingError = R.string.practice_microphone_permission_required)
        }
    }

    fun onMicrophonePermissionGranted() {
        _uiState.update {
            if (it.recordingError == R.string.practice_microphone_permission_required) it.copy(recordingError = null) else it
        }
    }

    fun onScreenStarted(isGuest: Boolean = false) {
        screenActive = true
        pricing.load()
        val signedIn = guest && !isGuest
        guest = isGuest
        if (signedIn) {
            cancelAudioRequests()
            _uiState.update {
                it.copy(
                    audioUrl = null,
                    questionAudioState = UiRequestState.Idle,
                    vocabularySuggestions = emptyList(),
                    vocabularySuggestionState = UiRequestState.Idle,
                    suggestionVoiceLocale = null,
                    suggestionAudioStates = emptyMap()
                )
            }
        }
    }

    fun onScreenStopped() {
        screenActive = false
        cancelBalanceCheck()
        if (recordingActive && !hasMinimumRecordingTime()) {
            cancelActiveRecording()
            _uiState.update { it.copy(recordingError = R.string.practice_recording_too_short) }
        } else {
            stopRecording()
        }
        audioPlayer.release()
        _uiState.update { it.copy(audioState = AudioState.IDLE) }
    }

    private fun cancelActiveRecording() {
        if (!recordingActive) return
        clearRecordingTimer()
        try {
            audioRecorder.cancelRecording()
        } catch (e: Exception) {
            Log.w("PracticeVM", "Failed to cancel recording", e)
        }
    }
    fun deleteRecording() {
        if (isSubmissionBusy()) return
        val audio = _uiState.value.recordedAudio
        uploadedRecording = null

        audio?.delete()

        audioPlayer.release()

        _uiState.update {
            it.copy(
                recordedAudio = null,
                audioState = AudioState.IDLE,
                recordingError = null,
                recordedPlaybackError = null,
                submitAudioState = UiRequestState.Idle,
                submitValidationError = null,
                submittedQuestionId = null
            )
        }
    }

    fun submitAudio() {
        if (guest || isSubmissionBusy() || recordingActive || _uiState.value.submitAudioState.recordingRejection != null) return
        val question = currentQuestion()
        if (question == null || question.questionId.isBlank()) {
            reportSubmitValidationError(R.string.practice_submit_question_required)
            return
        }
        if (pricing.state.value.prices?.practice?.get(question.part) == null) return
        val questionId = question.questionId
        val audioFile = _uiState.value.recordedAudio
        if (audioFile == null || !audioFile.isUsableRecording()) {
            reportSubmitValidationError(R.string.practice_recording_unavailable)
            return
        }
        _uiState.update {
            it.copy(
                submitAudioState = UiRequestState.Loading,
                submitValidationError = null,
                submittedQuestionId = null,
                audioState = AudioState.IDLE
            )
        }
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                audioPlayer.release()
                val audioFileId = uploadedRecording?.takeIf { it.file == audioFile }?.audioFileId
                    ?: attemptUseCase.uploadAudio(audioFile).also { fileId ->
                        ensureActive()
                        uploadedRecording = UploadedRecording(audioFile, fileId)
                    }
                attemptUseCase.createAttempt(
                    CreateAttemptParams(
                        questionId = questionId,
                        audioFileId = audioFileId
                    )
                )

                ensureActive()
                if (currentQuestion()?.questionId != questionId || _uiState.value.recordedAudio != audioFile) return@launch
                uploadedRecording = null
                runCatching { audioFile.delete() }.onFailure {
                    Log.w("PracticeVM", "Failed to delete submitted recording", it)
                }
                _uiState.update {
                    it.copy(
                        recordedAudio = null,
                        submitAudioState = UiRequestState.Success,
                        submittedQuestionId = questionId
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = e as? AppException ?: AppException.Unknow
                if (error is AppException.RecordingRejected) uploadedRecording = null
                if (e !is AppException) Log.e("PracticeVM", "Failed to submit practice recording", e)
                _uiState.update {
                    it.copy(submitAudioState = UiRequestState.Error(error))
                }
            }
        }
        submitJob = job
        job.invokeOnCompletion {
            if (submitJob === job) {
                submitJob = null
                _uiState.update {
                    if (it.submitAudioState == UiRequestState.Loading) it.copy(submitAudioState = UiRequestState.Idle) else it
                }
            }
        }
        job.start()
    }

    private fun cancelSubmission() {
        submitJob?.cancel()
        submitJob = null
        _uiState.update {
            if (it.submitAudioState == UiRequestState.Loading) it.copy(submitAudioState = UiRequestState.Idle) else it
        }
    }

    fun onSubmissionHandled() {
        _uiState.update {
            if (it.submitAudioState == UiRequestState.Success) {
                it.copy(
                    submitAudioState = UiRequestState.Idle,
                    submittedQuestionId = null,
                    showSuggestionDialog = false
                )
            } else it
        }
    }

    fun dismissSubmitError() {
        _uiState.update {
            if (it.submitAudioState is UiRequestState.Error) {
                it.copy(submitAudioState = UiRequestState.Idle, submitValidationError = null)
            } else it
        }
    }

    fun dismissInsufficientBalance() {
        if (_uiState.value.balanceCheckError == AppException.InsufficientBalance) {
            _uiState.update { it.copy(balanceCheckState = UiRequestState.Idle) }
        } else {
            dismissSubmitError()
        }
    }

    private fun reportSubmitValidationError(messageRes: Int) {
        _uiState.update {
            it.copy(submitAudioState = UiRequestState.Error(AppException.Validation), submitValidationError = messageRes)
        }
    }

    private fun isSubmissionBusy(): Boolean = submitJob?.isActive == true ||
        _uiState.value.submitAudioState == UiRequestState.Loading ||
        _uiState.value.submitAudioState == UiRequestState.Success

    private fun canShowSuggestionDialog(state: PracticeUiState): Boolean =
        screenActive && !recordingActive && !state.checkingBalance && state.recordedAudio == null && !isSubmissionBusy()

    fun openSuggestions() {
        if (!canShowSuggestionDialog(_uiState.value)) return
        val questionId = currentQuestion()?.questionId ?: return
        if (_uiState.value.vocabularySuggestionState == UiRequestState.Success) {
            _uiState.update { it.copy(showSuggestionDialog = true) }
            return
        }
        if (suggestionListJob?.isActive == true) return
        _uiState.update {
            it.copy(vocabularySuggestionState = UiRequestState.Loading)
        }
        suggestionListJob = viewModelScope.launch {
            try {
                val vocabularySuggestions = vocabularySuggestionsUseCase.getSuggestions(questionId)
                ensureActive()
                _uiState.update {
                    it.copy(
                        showSuggestionDialog = canShowSuggestionDialog(it),
                        vocabularySuggestionState = UiRequestState.Success,
                        vocabularySuggestions = vocabularySuggestions
                    )
                }
                if (vocabularySuggestions.any { it.ipaUs != null && it.ipaUk != null }) {
                    loadSuggestionVoiceLocale()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                ensureActive()
                _uiState.update {
                    it.copy(
                        vocabularySuggestionState = UiRequestState.Error(e)
                    )
                }
            } catch (e: Exception) {
                ensureActive()
                Log.e("PracticeVM", "Vocabulary suggestions request failed", e)
                _uiState.update {
                    it.copy(vocabularySuggestionState = UiRequestState.Error(AppException.Unknow))
                }
            }
        }
    }

    private suspend fun loadSuggestionVoiceLocale() {
        try {
            val locale = voiceUseCase.getPreferredVoiceLocale()
            _uiState.update { it.copy(suggestionVoiceLocale = locale) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("PracticeVM", "Could not resolve the preferred pronunciation accent", e)
        }
    }

    fun dismissSuggestions() {
        stopSuggestionAudio()
        _uiState.update { it.copy(showSuggestionDialog = false) }
    }

    fun stopSuggestionAudio() {
        if (_uiState.value.audioState != AudioState.PLAYING_SUGGESTION) return
        audioPlayer.release()
        _uiState.update { it.copy(audioState = AudioState.IDLE) }
    }

    fun playSuggestionAudio(suggestion: VocabularySuggestion){
        if (!screenActive || !_uiState.value.showSuggestionDialog || !checkRecording()) return
        val currentIndex = _uiState.value.vocabularySuggestions.indexOfFirst { it.id == suggestion.id }
        val currentSuggestion = _uiState.value.vocabularySuggestions.getOrNull(currentIndex) ?: return
        val audioUrl = currentSuggestion.audioUrl
        if (audioUrl.isNullOrBlank()) {
            getSuggestionAudio(currentIndex)
            return
        }
        try {
            audioPlayer.play(path = audioUrl)
            _uiState.update {
                it.copy(
                    audioState = AudioState.PLAYING_SUGGESTION,
                    suggestionAudioStates = it.suggestionAudioStates + (suggestion.id to UiRequestState.Success)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("PracticeVM", "Suggestion audio playback failed", e)
            audioPlayer.release()
            _uiState.update {
                it.copy(
                    audioState = AudioState.IDLE,
                    suggestionAudioStates = it.suggestionAudioStates +
                        (suggestion.id to UiRequestState.Error(AppException.Unknow))
                )
            }
        }
    }
    fun getSuggestionAudio(index: Int){
        val suggestion = uiState.value.vocabularySuggestions.getOrNull(index)
            ?: return

        if (!suggestion.audioUrl.isNullOrBlank()) {
            return
        }
        val suggestionId = suggestion.id
        if (suggestionAudioJobs[suggestionId]?.isActive == true) return
        _uiState.update {
            it.copy(suggestionAudioStates = it.suggestionAudioStates + (suggestionId to UiRequestState.Loading))
        }
        suggestionAudioJobs[suggestionId] = viewModelScope.launch {
            try {
                val audioUrl = vocabularySuggestionsUseCase.getSuggestionAudio(
                    suggestionId = suggestionId,
                    voiceId = voiceUseCase.getPreferredVoiceId()
                )
                ensureActive()
                _uiState.update { state ->

                    val currentIndex = state.vocabularySuggestions
                        .indexOfFirst { it.id == suggestionId }
                    if (currentIndex == -1) {
                        return@update state
                    }

                    val updatedSuggestions =
                        state.vocabularySuggestions.toMutableList()
                    updatedSuggestions[currentIndex] =
                        updatedSuggestions[currentIndex].copy(
                            audioUrl = audioUrl
                        )

                    state.copy(
                        vocabularySuggestions = updatedSuggestions,
                        suggestionAudioStates = state.suggestionAudioStates + (suggestionId to UiRequestState.Success)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                ensureActive()
                _uiState.update {
                    it.copy(suggestionAudioStates = it.suggestionAudioStates + (suggestionId to UiRequestState.Error(e)))
                }
            } catch (e: Exception) {
                ensureActive()
                Log.e("PracticeVM", "Suggestion audio request failed", e)
                _uiState.update {
                    it.copy(
                        suggestionAudioStates = it.suggestionAudioStates +
                            (suggestionId to UiRequestState.Error(AppException.Unknow))
                    )
                }
            }
        }
    }

    fun retryQuestionList() {
        if (currentQuestion()?.part == 3) loadPart3() else questionPager.retry()
    }

    private fun loadPart3() {
        val detail = _uiState.value.detail ?: return
        val parentId = followUpParentId ?: return
        if (followUpJob?.isActive == true) return
        _uiState.update { it.copy(followUpState = UiRequestState.Loading) }
        followUpJob = viewModelScope.launch {
            try {
                val children = questionPager.loadFollowUps(detail.forecastId, parentId)
                ensureActive()
                _uiState.update { it.copy(followUps = children, followUpState = UiRequestState.Success) }
                if (detail.question.part == 2 && screenActive && !_uiState.value.showSuggestionDialog &&
                    !recordingActive && _uiState.value.recordedAudio == null
                ) switchPart(3)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                _uiState.update {
                    it.copy(followUpState = UiRequestState.Error(error as? AppException ?: AppException.Unknow))
                }
            }
        }
    }

    fun switchPart(part: Int) {
        val state = _uiState.value
        val detail = state.detail ?: return
        if (!canChangeQuestion()) return
        when {
            detail.question.part == 3 && part == 2 -> detail.parent?.id?.let(::openQuestion)
            detail.question.part == 2 && part == 3 -> {
                val children = state.followUps ?: return loadPart3()
                val target = children.firstOrNull { it.id == lastChildId } ?: children.firstOrNull()
                target?.let(::selectQuestion)
            }
        }
    }
}
