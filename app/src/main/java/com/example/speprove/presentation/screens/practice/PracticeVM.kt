package com.example.speprove.presentation.screens.practice

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.local.PracticeBookmark
import com.example.speprove.data.local.PracticeProgressStore
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.file.AudioPurpose
import com.example.speprove.domain.models.question.PracticeQuestionGroup
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.speakingSession.SpeakingSessionMode
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.domain.useCases.VocabularySuggestionsUseCase
import com.example.speprove.presentation.common.UiEvent
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.io.File

private const val QUESTION_PAGE_SIZE = 20

@HiltViewModel
class PracticeVM @Inject constructor(
    private val questionUseCase: QuestionUseCase,
    private val audioPlayer: AudioPlayer,
    private val audioRecorder: AudioRecorder,
    private val attemptUseCase: AttemptUseCase,
    private val voiceUseCase: VoiceUseCase,
    private val vocabularySuggestionsUseCase: VocabularySuggestionsUseCase,
    private val progress: PracticeProgressStore
): ViewModel() {
    private val _uiState = MutableStateFlow(PracticeUiState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    val audioPlayerState = audioPlayer.state
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AudioPlayerState()
        )

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private var questionAudioJob: Job? = null
    private var recordingActive = false
    private var screenActive = false
    private var questionListJob: Job? = null
    private var questionListRequest: QuestionListRequest? = null
    private var questionGroup: PracticeQuestionGroup? = null
    private var submitJob: Job? = null
    private var uploadedRecording: UploadedRecording? = null
    private var suggestionListJob: Job? = null
    private val suggestionAudioJobs = mutableMapOf<String, Job>()

    private data class UploadedRecording(val file: File, val audioFileId: String)

    private fun currentQuestion(): Question? {
        val state = _uiState.value
        return if (state.part == 3) {
            state.selectedQuestion?.childPart3?.getOrNull(state.selectedPart3Index)
        } else {
            state.selectedQuestion
        }
    }

    private fun resetQuestionState() {
        cancelActiveRecording()
        cancelSubmission()
        uploadedRecording = null
        questionAudioJob?.cancel()
        suggestionListJob?.cancel()
        suggestionAudioJobs.values.forEach { it.cancel() }
        suggestionAudioJobs.clear()
        audioPlayer.release()
        _uiState.update {
            it.copy(
                audioUrl = null,
                questionAudioState = UiRequestState.Idle,
                audioState = AudioState.IDLE,
                recordedAudio = null,
                recordingError = null,
                recordedPlaybackError = null,
                submitAudioState = UiRequestState.Idle,
                submitValidationError = null,
                submittedQuestionId = null,
                isQuestionVisible = false,
                showSuggestionDialog = false,
                vocabularySuggestionState = UiRequestState.Idle,
                vocabularySuggestions = emptyList(),
                suggestionAudioStates = emptyMap()
            )
        }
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
    fun selectQuestion(question: Question) = openQuestion(question, null)

    fun canChangeQuestion(): Boolean = checkRecording() && _uiState.value.recordedAudio == null

    fun closeQuestion() {
        if (!canChangeQuestion()) return
        resetQuestionState()
        _uiState.update {
            it.copy(
                selectedQuestion = null,
                selectedPart3Index = 0,
                part = questionListRequest?.part
            )
        }
    }

    private fun openQuestion(question: Question, childId: String?) {
        if (!canChangeQuestion()) return
        val state = _uiState.value
        if (childId == null && state.selectedQuestion?.id == question.id && state.part == question.part) return
        resetQuestionState()
        val childIndex = question.childPart3.orEmpty().indexOfFirst { it.id == childId }
        _uiState.update {
            it.copy(
                selectedQuestion = question,
                part = if (childIndex >= 0) 3 else question.part,
                selectedPart3Index = childIndex.coerceAtLeast(0)
            )
        }
        onQuestionChanged()
    }
    private fun onQuestionChanged() {
        val question = currentQuestion() ?: return
        val forecastId = questionListRequest?.forecastId ?: return
        progress.save(PracticeBookmark(forecastId, question.id, question.part, question.content))
        loadQuestionAudio()
    }

    fun loadQuestions(forecastId: String, part: Int?, forecastTopicId: String?, category: String?, targetId: String?) {
        loadQuestionList(
            QuestionListRequest(
                forecastId = forecastId,
                part = part,
                forecastTopicId = if (part == 1) forecastTopicId else null,
                category = if (part == 2) category else null,
                targetId = targetId
            )
        )
    }

    fun retryQuestionList() {
        val request = questionListRequest ?: return
        val state = _uiState.value
        if (questionListJob?.isActive == true || state.practiceState == UiRequestState.Loading) return

        val error = state.practiceState as? UiRequestState.Error
        if (request.targetId != null && questionGroup != null &&
            error != null && error.exception != AppException.NotFound
        ) {
            val nextPage = (state.questionPagination?.page ?: 0) + 1
            fetchQuestionPages(request, startPage = nextPage)
        } else {
            loadQuestionList(request, force = true)
        }
    }

    fun loadMoreQuestions() {
        val request = questionListRequest ?: return
        val state = _uiState.value
        val pagination = state.questionPagination ?: return
        if (state.practiceState != UiRequestState.Success || !pagination.hasNext ||
            questionListJob?.isActive == true
        ) return
        fetchQuestionPages(request, startPage = pagination.page + 1, appending = true)
    }

    private fun loadQuestionList(request: QuestionListRequest, force: Boolean = false) {
        if (questionListRequest == request) {
            if (questionListJob?.isActive == true || _uiState.value.practiceState == UiRequestState.Loading) return
            if (!force && _uiState.value.practiceState != UiRequestState.Idle) return
        }
        cancelQuestionLoading()
        questionListRequest = request
        questionGroup = null
        resetQuestionState()
        _uiState.update {
            it.copy(
                practiceState = UiRequestState.Loading,
                questions = emptyList(),
                questionPagination = null,
                loadMoreQuestionsState = UiRequestState.Idle,
                selectedQuestion = null,
                selectedPart3Index = 0,
                part = request.part
            )
        }
        if (!request.isValid) {
            _uiState.update { it.copy(practiceState = UiRequestState.Error(AppException.BadRequest)) }
            return
        }
        fetchQuestionPages(request, startPage = 1)
    }

    private fun fetchQuestionPages(request: QuestionListRequest, startPage: Int, appending: Boolean = false) {
        _uiState.update {
            if (appending) it.copy(loadMoreQuestionsState = UiRequestState.Loading)
            else it.copy(practiceState = UiRequestState.Loading)
        }
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            var page = startPage
            try {
                val group = questionGroup ?: if (request.targetId != null) {
                    questionUseCase.getPracticeQuestionGroup(request.targetId)
                } else {
                    PracticeQuestionGroup(
                        part = request.part ?: throw AppException.BadRequest,
                        topicId = request.forecastTopicId,
                        category = request.category
                    )
                }
                ensureActive()
                questionGroup = group
                val targetId = request.targetId.takeUnless { appending }
                var loadNextPage: Boolean
                do {
                    val result = questionUseCase.getQuestionPage(
                        forecastId = request.forecastId,
                        part = group.part,
                        topicId = group.topicId,
                        category = group.category,
                        page = page,
                        limit = QUESTION_PAGE_SIZE,
                        search = ""
                    )
                    ensureActive()
                    val targetQuestion = targetId?.let { id ->
                        result.items.firstOrNull { it.containsForecastQuestion(id) }
                    }
                    val needsMoreQuestions = if (targetId == null) result.items.isEmpty() else targetQuestion == null
                    loadNextPage = result.pagination.hasNext && needsMoreQuestions
                    if (!loadNextPage && targetId != null) {
                        openQuestion(targetQuestion ?: throw AppException.NotFound, targetId)
                    }
                    _uiState.update {
                        it.copy(
                            practiceState = if (loadNextPage && !appending) UiRequestState.Loading else UiRequestState.Success,
                            questions = (it.questions + result.items).distinctBy { question -> question.id },
                            questionPagination = result.pagination,
                            loadMoreQuestionsState = if (loadNextPage && appending) UiRequestState.Loading else UiRequestState.Idle
                        )
                    }
                    page++
                } while (loadNextPage)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = e as? AppException ?: AppException.Unknow
                if (!appending && error == AppException.NotFound && request.targetId != null) {
                    progress.forgetIfMissing(request.targetId)
                }
                if (e !is AppException) Log.e("PracticeVM", "Failed to load practice questions at page $page", e)
                _uiState.update {
                    if (appending) it.copy(loadMoreQuestionsState = UiRequestState.Error(error))
                    else it.copy(practiceState = UiRequestState.Error(error))
                }
            }
        }
        questionListJob = job
        job.invokeOnCompletion {
            if (questionListJob === job) {
                questionListJob = null
                clearQuestionLoadingState()
            }
        }
        job.start()
    }

    fun cancelQuestionLoading() {
        val job = questionListJob
        questionListJob = null
        job?.cancel()
        clearQuestionLoadingState()
    }

    private fun clearQuestionLoadingState() {
        _uiState.update {
            when {
                it.practiceState == UiRequestState.Loading -> it.copy(practiceState = UiRequestState.Idle)
                it.loadMoreQuestionsState == UiRequestState.Loading -> it.copy(loadMoreQuestionsState = UiRequestState.Idle)
                else -> it
            }
        }
    }

    private data class QuestionListRequest(
        val forecastId: String,
        val part: Int?,
        val forecastTopicId: String?,
        val category: String?,
        val targetId: String?
    ) {
        val isValid: Boolean
            get() = forecastId.isNotBlank() && (!targetId.isNullOrBlank() || when (part) {
                1 -> !forecastTopicId.isNullOrBlank()
                2 -> !category.isNullOrBlank()
                else -> false
            })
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
                if (audioUrl.isNullOrBlank()) throw AppException.InvalidServerResponse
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
    fun playQuestion(){
        val state = _uiState.value
        if (!screenActive || recordingActive || state.recordedAudio != null || isSubmissionBusy()) {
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
        val player = audioPlayer.state.value
        if (player.url == file.absolutePath && player.isLoading) return
        try {
            when {
                player.url == file.absolutePath && player.isPlaying -> {
                    audioPlayer.pause()
                    _uiState.update { it.copy(audioState = AudioState.PAUSED_RECORD) }
                }
                player.url == file.absolutePath && !player.error && player.duration > 0 &&
                    player.currentPosition < player.duration -> {
                    audioPlayer.resume()
                    _uiState.update {
                        it.copy(audioState = AudioState.PLAYING_RECORD, recordedPlaybackError = null)
                    }
                }
                else -> {
                    audioPlayer.play(path = file.absolutePath)
                    _uiState.update { it.copy(audioState = AudioState.PLAYING_RECORD, recordedPlaybackError = null) }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordedPlaybackFailed(e)
        }
    }

    fun seekRecordedAudio(position: Int) {
        if (!screenActive || recordingActive || isSubmissionBusy()) return
        val path = _uiState.value.recordedAudio?.absolutePath ?: return
        val player = audioPlayer.state.value
        if (player.url != path || player.isLoading || player.error || player.duration <= 0) return
        try {
            audioPlayer.seekTo(position.coerceIn(0, player.duration))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordedPlaybackFailed(e)
        }
    }

    private fun playableRecording(): File? {
        val file = _uiState.value.recordedAudio
        if (file == null || !file.isFile || !file.canRead() || file.length() == 0L) {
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
        cancelQuestionLoading()
        cancelSubmission()
        Log.d("PracticeVM", "CLEARED ${hashCode()}")
        super.onCleared()
    }

    fun startRecording(expectedQuestionId: String? = null) {
        if (expectedQuestionId != null && currentQuestion()?.id != expectedQuestionId) return
        if (!screenActive || !canStartRecording()) return
        try {
            audioPlayer.release()
            audioRecorder.startRecording()
            recordingActive = true
            _uiState.update {
                it.copy(
                    audioState = AudioState.RECORDING,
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

    fun canStartRecording(): Boolean = !recordingActive && !isSubmissionBusy() &&
        _uiState.value.practiceState == UiRequestState.Success &&
        currentQuestion()?.id?.isNotBlank() == true && _uiState.value.recordedAudio == null

    fun stopRecording() {
        if (!recordingActive) return
        recordingActive = false
        try {
            val file = audioRecorder.stopRecording()
            if (file == null || !file.isFile || !file.canRead() || file.length() == 0L) {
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

    fun onScreenStarted() {
        screenActive = true
    }

    fun onScreenStopped() {
        screenActive = false
        stopRecording()
        audioPlayer.release()
        _uiState.update { it.copy(audioState = AudioState.IDLE) }
    }

    private fun cancelActiveRecording() {
        if (!recordingActive) return
        recordingActive = false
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
        if (isSubmissionBusy() || recordingActive) return
        val questionId = currentQuestion()?.id?.takeIf { it.isNotBlank() }
        if (questionId == null) {
            reportSubmitValidationError(R.string.practice_submit_question_required)
            return
        }
        val audioFile = _uiState.value.recordedAudio
        if (audioFile == null || !audioFile.isFile || !audioFile.canRead() || audioFile.length() == 0L) {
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
                    ?: attemptUseCase.uploadAudio(audioFile, AudioPurpose.PRACTICE.value).also { fileId ->
                        ensureActive()
                        uploadedRecording = UploadedRecording(audioFile, fileId)
                    }
                attemptUseCase.createAttempt(
                    CreateAttemptParams(
                        forecastQuestionId = questionId,
                        audioFileId = audioFileId,
                        mode = SpeakingSessionMode.PRACTICE.value
                    )
                )

                ensureActive()
                if (currentQuestion()?.id != questionId || _uiState.value.recordedAudio != audioFile) return@launch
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

    private fun reportSubmitValidationError(messageRes: Int) {
        _uiState.update {
            it.copy(submitAudioState = UiRequestState.Error(AppException.Validation), submitValidationError = messageRes)
        }
    }

    private fun isSubmissionBusy(): Boolean = submitJob?.isActive == true ||
        _uiState.value.submitAudioState == UiRequestState.Loading ||
        _uiState.value.submitAudioState == UiRequestState.Success

    private fun canShowSuggestionDialog(state: PracticeUiState): Boolean =
        screenActive && !recordingActive && state.recordedAudio == null && !isSubmissionBusy()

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
                val vocabularySuggestions = vocabularySuggestionsUseCase(questionId = questionId)
                ensureActive()
                _uiState.update {
                    it.copy(
                        showSuggestionDialog = canShowSuggestionDialog(it),
                        vocabularySuggestionState = UiRequestState.Success,
                        vocabularySuggestions = vocabularySuggestions
                    )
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
                if (audioUrl.isNullOrBlank()) throw AppException.InvalidServerResponse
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

    fun switchPart(part: Int){
        val state = _uiState.value
        if (state.part == part || !canChangeQuestion()) return
        if (part == 3 && state.selectedQuestion?.childPart3.isNullOrEmpty()) return
        resetQuestionState()
        _uiState.update {
            it.copy(
                part = part
            )
        }
        onQuestionChanged()
    }
    fun switchPart3Index(index: Int){
        if (_uiState.value.selectedPart3Index == index || !canChangeQuestion()) return
        if (_uiState.value.selectedQuestion?.childPart3?.getOrNull(index) == null) return
        resetQuestionState()
        _uiState.update {
            it.copy(
                selectedPart3Index = index
            )
        }
        onQuestionChanged()
    }
}
