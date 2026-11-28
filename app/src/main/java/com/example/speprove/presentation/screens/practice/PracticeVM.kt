package com.example.speprove.presentation.screens.practice

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.file.AudioPurpose
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.speakingSession.SpeakingSessionMode
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.VocabularySuggestionsUseCase
import com.example.speprove.presentation.common.UiEvent
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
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

private const val PRACTICE_VOICE_ID = "6a39327951e4e740bc28e90f"

@HiltViewModel
class PracticeVM @Inject constructor(
    private val questionUseCase: QuestionUseCase,
    private val audioPlayer: AudioPlayer,
    private val audioRecorder: AudioRecorder,
    private val attemptUseCase: AttemptUseCase,
    private val vocabularySuggestionsUseCase: VocabularySuggestionsUseCase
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
    private var suggestionListJob: Job? = null
    private val suggestionAudioJobs = mutableMapOf<String, Job>()

    private fun currentQuestion(): Question? {
        val state = _uiState.value
        return if (state.part == 3) {
            state.selectedQuestion?.childPart3?.getOrNull(state.selectedPart3Index)
        } else {
            state.selectedQuestion
        }
    }

    private fun resetQuestionState() {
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
                isQuestionVisible = false,
                vocabularySuggestionState = UiRequestState.Idle,
                vocabularySuggestions = emptyList(),
                suggestionAudioStates = emptyMap()
            )
        }
    }
    fun checkRecording(): Boolean {

        if (uiState.value.audioState == AudioState.RECORDING) {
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
    fun checkPlayingAudio(){
        if ((uiState.value.audioState == AudioState.PLAYING_RECORD ||
                uiState.value.audioState == AudioState.PLAYING_QUESTION) && audioPlayer.state.value.isPlaying
        ) {
            pauseAudio()
        }
    }
    fun selectQuestion(question: Question) {
        if (!checkRecording()) return
        resetQuestionState()
        _uiState.update {
            it.copy(
                selectedQuestion = question,
                part = question.part,
                selectedPart3Index = 0
            )
        }
        loadQuestionAudio()
    }
    fun getListPart1Question(forecastId: String, forecastTopicId: String){
        if(uiState.value.practiceState == UiRequestState.Loading){
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    practiceState = UiRequestState.Loading,
                    part = 1

                )
            }

            try {
                val questions = questionUseCase.getListPart1Question(forecastId, forecastTopicId)
                _uiState.update {
                    it.copy(
                        practiceState = UiRequestState.Success,
                        questions = questions
                    )
                }
            }
            catch (e: AppException){
                _uiState.update {
                    it.copy(
                        practiceState = UiRequestState.Error(e)

                    )
                }
            }
        }
    }

    fun getListPart2Question(forecastId: String, category: String){
        if(uiState.value.practiceState == UiRequestState.Loading){
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    practiceState = UiRequestState.Loading,
                    part = 2

                )
            }

            try {
                val questions = questionUseCase.getListPart2Question(forecastId, category)
                _uiState.update {
                    it.copy(
                        practiceState = UiRequestState.Success,
                        questions = questions
                    )
                }
            }
            catch (e: AppException){
                _uiState.update {
                    it.copy(
                        practiceState = UiRequestState.Error(e)

                    )
                }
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
                val audioUrl = questionUseCase.getAudioQuestion(questionId, PRACTICE_VOICE_ID)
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
        if (uiState.value.audioState == AudioState.RECORDING) {
            return
        }
        val audioUrl = _uiState.value.audioUrl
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
        when (_uiState.value.audioState) {

            AudioState.PLAYING_RECORD -> {
                audioPlayer.pause()

                _uiState.update {
                    it.copy(
                        audioState = AudioState.PAUSED_RECORD
                    )
                }
            }

            AudioState.PAUSED_RECORD -> {
                audioPlayer.resume()

                _uiState.update {
                    it.copy(
                        audioState = AudioState.PLAYING_RECORD
                    )
                }
            }

            else -> {
                playMyRecord()
            }
        }
    }

    fun playMyRecord(){
        checkPlayingAudio()
        val audio = _uiState.value.recordedAudio ?: return
        audioPlayer.play(path = audio.absolutePath)
        _uiState.update {
            it.copy(
                audioState = AudioState.PLAYING_RECORD
            )
        }
    }

    fun seekRecordedAudio(position: Int) {
        audioPlayer.seekTo(position)
    }
    fun pauseAudio(){
        audioPlayer.pause()

        _uiState.update {
            it.copy(audioState = AudioState.PAUSED_RECORD,)
        }
    }

    override fun onCleared() {
        Log.d("PracticeVM", "CLEARED ${hashCode()}")
        audioPlayer.release()
        audioRecorder.release()
        super.onCleared()
    }

    fun toggleRecording() {
        if (uiState.value.audioState != AudioState.RECORDING) {
            startRecording()
        } else {
            stopRecording()
        }
    }
    fun startRecording() {
        audioPlayer.release()
        checkPlayingAudio()
        audioRecorder.startRecording()

        _uiState.update {
            it.copy(
                audioState = AudioState.RECORDING
            )
        }
    }
    fun stopRecording() {
        val file = audioRecorder.stopRecording()

        _uiState.update {
            it.copy(
                audioState = AudioState.IDLE,
                recordedAudio = file
            )
        }
    }
    fun deleteRecording() {
        val audio = _uiState.value.recordedAudio

        audio?.delete()

        audioPlayer.release()

        _uiState.update {
            it.copy(
                recordedAudio = null,
                audioState = AudioState.IDLE,
                submitAudioState = UiRequestState.Idle
            )
        }
    }

    fun submitAudio() {
        val questionId = currentQuestion()?.id ?: return
        val audioFile = uiState.value.recordedAudio ?: return

        if (!audioFile.exists() || audioFile.length() == 0L) {
            return
        }
        viewModelScope.launch {
            audioPlayer.release()

            _uiState.update {
                it.copy(
                    submitAudioState = UiRequestState.Loading
                )
            }

            try {
                attemptUseCase.submitAudio(
                    forecastQuestionId = questionId,
                    audioFile = audioFile,
                    purpose = AudioPurpose.PRACTICE.value,
                    mode = SpeakingSessionMode.PRACTICE.value
                )

                _uiState.update {
                    it.copy(
                        submitAudioState = UiRequestState.Success
                    )
                }

            } catch (e: AppException) {

                _uiState.update {
                    it.copy(
                        submitAudioState = UiRequestState.Error(e)
                    )
                }
            }
        }
    }

    fun getListSuggestion(){
        val questionId = currentQuestion()?.id ?: return
        if (suggestionListJob?.isActive == true) return
        suggestionAudioJobs.values.forEach { it.cancel() }
        suggestionAudioJobs.clear()
        _uiState.update {
            it.copy(
                vocabularySuggestionState = UiRequestState.Loading,
                vocabularySuggestions = emptyList(),
                suggestionAudioStates = emptyMap()
            )
        }
        suggestionListJob = viewModelScope.launch {
            try {
                val vocabularySuggestions = vocabularySuggestionsUseCase(questionId = questionId)
                ensureActive()
                _uiState.update {
                    it.copy(
                        vocabularySuggestionState = UiRequestState.Success,
                        vocabularySuggestions = vocabularySuggestions
                    )
                }
                getSuggestionAudio(0)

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

    fun playSuggestionAudio(suggestion: VocabularySuggestion){
        if (!checkRecording()) return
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
                    audioState = AudioState.IDLE,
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
                    voiceId = PRACTICE_VOICE_ID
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
        if (_uiState.value.part == part || !checkRecording()) return
        resetQuestionState()
        _uiState.update {
            it.copy(
                part = part
            )
        }
        loadQuestionAudio()
    }
    fun switchPart3Index(index: Int){
        if (_uiState.value.selectedPart3Index == index || !checkRecording()) return
        if (_uiState.value.selectedQuestion?.childPart3?.getOrNull(index) == null) return
        resetQuestionState()
        _uiState.update {
            it.copy(
                selectedPart3Index = index
            )
        }
        loadQuestionAudio()
    }
}
