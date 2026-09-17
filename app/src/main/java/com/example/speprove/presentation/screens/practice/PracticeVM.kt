package com.example.speprove.presentation.screens.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.file.AudioPurpose
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.question.SpeakingSessionMode
import com.example.speprove.domain.models.question.VocabularySuggestion
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.domain.useCases.SubmitAudioUseCase
import com.example.speprove.domain.useCases.VocabularySuggestionsUseCase
import com.example.speprove.presentation.common.UiEvent
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

@HiltViewModel
class PracticeVM @Inject constructor(
    private val questionUseCase: QuestionUseCase,
    private val audioPlayer: AudioPlayer,
    private val audioRecorder: AudioRecorder,
    private val submitAudioUseCase: SubmitAudioUseCase,
    private val vocabularySuggestionsUseCase: VocabularySuggestionsUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(PracticeUiState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private fun resetQuestionState() {
        _uiState.update {
            it.copy(
                audioUrl = null,
                audioState = AudioState.IDLE,
                recordedAudio = null,
                isQuestionVisible = false,
                practiceState = UiRequestState.Idle,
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
                selectedQuestion = question
            )
        }
        getAudioUrl(question.id, "6a39327951e4e740bc28e90f")
    }
    fun getListQuestion(topicId: String){
        if(uiState.value.practiceState == UiRequestState.Loading){
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    practiceState = UiRequestState.Loading
                )
            }

            try {
                val questions = questionUseCase.getListQuestion(topicId)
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
        audioPlayer.play(
            path = audioUrl,
            onStarted = {
                _uiState.update {
                    it.copy(
                        audioState = AudioState.PLAYING_QUESTION
                    )
                }
            },
            onCompleted = {
                _uiState.update {
                    it.copy(audioState = AudioState.IDLE)
                }
            },

            onError = {
                _uiState.update {
                    it.copy(audioState = AudioState.IDLE)
                }
            }
        )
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

                updateRecordedAudioPosition()
            }

            else -> {
                playMyRecord()
            }
        }
    }

    fun playMyRecord(){
        checkPlayingAudio()
        val audio = _uiState.value.recordedAudio ?: return
        audioPlayer.play(
            path = audio.absolutePath,
            onStarted = {
                _uiState.update {
                    it.copy(
                        audioState = AudioState.PLAYING_RECORD,
                        recordedAudioDuration = audioPlayer.getDuration()
                    )
                }
                updateRecordedAudioPosition()
            },
            onCompleted = {
                _uiState.update {
                    it.copy(audioState = AudioState.IDLE,)
                }
            },

            onError = {
                _uiState.update {
                    it.copy(audioState = AudioState.IDLE,)
                }
            }
        )
    }
    private fun updateRecordedAudioPosition() {
        viewModelScope.launch {
            while (
                uiState.value.audioState == AudioState.PLAYING_RECORD
            ) {
                val position = audioPlayer.getCurrentPosition()

                _uiState.update {
                    it.copy(
                        recordedAudioPosition = position
                    )
                }

                delay(100)
            }
        }
    }

    fun seekRecordedAudio(position: Int) {
        audioPlayer.seekTo(position)

        _uiState.update {
            it.copy(
                recordedAudioPosition = position
            )
        }
    }
    fun pauseAudio(){
        audioPlayer.pause()

        _uiState.update {
            it.copy(audioState = AudioState.PAUSED_RECORD,)
        }
        updateRecordedAudioPosition()
    }
    fun stopAudio(){
        audioPlayer.stop()

        _uiState.update {
            it.copy(audioState = AudioState.IDLE,)
        }
    }

    override fun onCleared() {
        audioPlayer.release()
        super.onCleared()
    }

    fun startRecording() {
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
                recordedAudioPosition = 0,
                recordedAudioDuration = 0,
                audioState = AudioState.IDLE
            )
        }
    }

    fun submitAudio() {
        val questionId = uiState.value.selectedQuestion?.id ?: return
        val audioFile = uiState.value.recordedAudio ?: return

        if (!audioFile.exists() || audioFile.length() == 0L) {
            return
        }
        viewModelScope.launch {

            _uiState.update {
                it.copy(
                    submitAudioState = UiRequestState.Loading
                )
            }

            try {
                submitAudioUseCase(
                    forecastQuestionId = questionId,
                    audioFile = audioFile,
                    purpose = AudioPurpose.PRACTICE,
                    mode = SpeakingSessionMode.PRACTICE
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
        val questionId = uiState.value.selectedQuestion?.id ?: return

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
        audioPlayer.play(
            path = audioUrl,
            onStarted = {

            },
            onCompleted = {

            },

            onError = {

            }
        )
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

                    val updatedSuggestions =
                        state.vocabularySuggestions.toMutableList()

                    updatedSuggestions[index] = suggestion.copy(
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

}