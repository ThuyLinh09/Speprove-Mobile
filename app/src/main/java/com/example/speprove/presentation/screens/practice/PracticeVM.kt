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

    private fun resetQuestionState() {
        audioPlayer.stop()
        _uiState.update {
            it.copy(
                audioUrl = null,
                audioState = AudioState.IDLE,
                recordedAudio = null,
                isQuestionVisible = false,
                vocabularySuggestionState = UiRequestState.Idle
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
        if(uiState.value.audioState == AudioState.PLAYING_RECORD || uiState.value.audioState == AudioState.PLAYING_QUESTION){
            pauseAudio()
        }
    }
    fun selectQuestion(question: Question) {
        checkPlayingAudio()
        resetQuestionState()
        _uiState.update {
            it.copy(
                selectedQuestion = question,
                part = question.part,
                selectedPart3Index = 0
            )
        }
        getAudioUrl(question.questionId, "6a39327951e4e740bc28e90f")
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

    fun getAudioUrl(questionId: String, voiceId: String){
        viewModelScope.launch {
            try{
                val audioUrlResponse = questionUseCase.getAudioQuestion(questionId, voiceId)
                _uiState.update {
                    it.copy(
                        audioUrl = audioUrlResponse.audioUrl,
                        isQuestionVisible = false
                    )
                }
                playQuestion()
            }
            catch (e: AppException){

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
        checkPlayingAudio()
        if (uiState.value.audioState == AudioState.RECORDING) {
            return
        }
        val audioUrl = _uiState.value.audioUrl ?: return
        audioPlayer.play(path = audioUrl)
        _uiState.update {
            it.copy(
                audioState = AudioState.PLAYING_QUESTION
            )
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
        audioPlayer.stop()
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

        audioPlayer.stop()

        _uiState.update {
            it.copy(
                recordedAudio = null,
                audioState = AudioState.IDLE,
                submitAudioState = UiRequestState.Idle
            )
        }
    }

    fun submitAudio() {
        val selectedQuestion = uiState.value.selectedQuestion
        val questionId = if(uiState.value.part != 3){
            selectedQuestion?.id ?: return
        }else{
            selectedQuestion?.childPart3?.get(uiState.value.selectedPart3Index)?.id ?: return
        }
        val audioFile = uiState.value.recordedAudio ?: return

        if (!audioFile.exists() || audioFile.length() == 0L) {
            return
        }
        viewModelScope.launch {
            audioPlayer.stop()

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
        val selectedQuestion = uiState.value.selectedQuestion
        val questionId = if(selectedQuestion?.part != 3){
            selectedQuestion?.id ?: return
        }else{
            selectedQuestion.childPart3?.get(uiState.value.selectedPart3Index)?.id ?: return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    vocabularySuggestionState = UiRequestState.Loading
                )
            }

            try {
                val vocabularySuggestions = vocabularySuggestionsUseCase(questionId = questionId)

                _uiState.update {
                    it.copy(
                        vocabularySuggestionState = UiRequestState.Success,
                        vocabularySuggestions = vocabularySuggestions
                    )
                }
                getSuggestionAudio(0)

            } catch (e: AppException) {

                _uiState.update {
                    it.copy(
                        vocabularySuggestionState = UiRequestState.Error(e)
                    )
                }
            }
        }
    }

    fun playSuggestionAudio(suggestion: VocabularySuggestion){
        val audioUrl = suggestion.audioUrl ?: return
        audioPlayer.play(path = audioUrl)
    }
    fun getSuggestionAudio(index: Int){
        val suggestion = uiState.value.vocabularySuggestions.getOrNull(index)
            ?: return

        if (suggestion.audioUrl != null) {
            return
        }

        viewModelScope.launch {
            try {
                val suggestionId = suggestion.id
                val response = vocabularySuggestionsUseCase.getSuggestionAudio(
                    suggestionId = suggestionId,
                    voiceId = "6a39327951e4e740bc28e90f"
                )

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
                            audioUrl = response.audioUrl
                        )

                    state.copy(
                        vocabularySuggestions = updatedSuggestions
                    )
                }
            } catch (e: AppException) {
                // handle error
            }
        }
    }

    fun switchPart(part: Int){
        _uiState.update {
            it.copy(
                part = part
            )
        }
    }
    fun switchPart3Index(index: Int){
        _uiState.update {
            it.copy(
                selectedPart3Index = index
            )
        }
    }
}