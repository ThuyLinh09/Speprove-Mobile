package com.example.speprove.presentation.screens.voiceRoomDetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.domain.useCases.VocabularySuggestionsUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

data class RoomAudioClip(val questionId: String, val vocabularyId: String? = null)

data class RoomStudyState(
    val vocabularyQuestionId: String? = null,
    val vocabulary: List<VocabularySuggestion> = emptyList(),
    val vocabularyRequest: UiRequestState = UiRequestState.Idle,
    val voiceLocale: String? = null,
    val clip: RoomAudioClip? = null,
    val playback: UiRequestState = UiRequestState.Idle
)

@HiltViewModel
class VoiceRoomStudyVM @Inject constructor(
    private val questions: QuestionUseCase,
    private val suggestions: VocabularySuggestionsUseCase,
    private val voices: VoiceUseCase,
    private val player: AudioPlayer
) : ViewModel() {
    private val _state = MutableStateFlow(RoomStudyState())
    val state = _state.asStateFlow()
    private var vocabularyJob: Job? = null
    private var audioJob: Job? = null

    fun showVocabulary(questionId: String?) {
        vocabularyJob?.cancel()
        val clip = _state.value.clip
        if (clip != null && (clip.vocabularyId != null || questionId != null && clip.questionId != questionId)) {
            stopAudio()
        }
        _state.update {
            it.copy(
                vocabularyQuestionId = questionId,
                vocabulary = emptyList(),
                vocabularyRequest = if (questionId == null) UiRequestState.Idle else UiRequestState.Loading
            )
        }
        if (questionId == null) return
        vocabularyJob = viewModelScope.launch {
            val words = loadWords(questionId) ?: return@launch
            if (words.any { it.ipaUs != null && it.ipaUk != null }) loadVoiceLocale()
        }
    }

    private suspend fun loadWords(questionId: String): List<VocabularySuggestion>? {
        val words = try {
            suggestions.getSuggestions(questionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            _state.update { it.copy(vocabularyRequest = UiRequestState.Error(e as? AppException ?: AppException.Unknow)) }
            return null
        }
        currentCoroutineContext().ensureActive()
        _state.update { it.copy(vocabulary = words, vocabularyRequest = UiRequestState.Success) }
        return words
    }

    private suspend fun loadVoiceLocale() {
        val locale = try {
            voices.getPreferredVoiceLocale()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        currentCoroutineContext().ensureActive()
        _state.update { it.copy(voiceLocale = locale) }
    }

    fun toggleAudio(clip: RoomAudioClip) {
        val current = _state.value
        stopAudio()
        if (current.clip == clip && current.playback !is UiRequestState.Error) return
        _state.update { it.copy(clip = clip, playback = UiRequestState.Loading) }
        audioJob = viewModelScope.launch {
            try {
                playClip(clip)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                player.release()
                _state.update { it.copy(playback = UiRequestState.Error(e as? AppException ?: AppException.Unknow)) }
            }
        }
    }

    private suspend fun playClip(clip: RoomAudioClip) {
        val voiceId = voices.getPreferredVoiceId()
        val url = if (clip.vocabularyId == null) {
            questions.getAudioQuestion(clip.questionId, voiceId)
        } else {
            suggestions.getSuggestionAudio(clip.vocabularyId, voiceId)
        }
        currentCoroutineContext().ensureActive()
        player.play(url)
        val ready = withTimeoutOrNull(20_000) { player.state.first { !it.isLoading } }
            ?: throw AppException.ServiceTimeout
        if (ready.error) throw AppException.InvalidServerResponse
        _state.update { it.copy(playback = UiRequestState.Success) }
        if (player.state.first { it.isComplete || it.error }.error) throw AppException.InvalidServerResponse
        player.release()
        _state.update { it.copy(clip = null, playback = UiRequestState.Idle) }
    }

    fun stopAudio() {
        audioJob?.cancel()
        player.release()
        _state.update { it.copy(clip = null, playback = UiRequestState.Idle) }
    }

    fun clearStudy() {
        vocabularyJob?.cancel()
        stopAudio()
        _state.value = RoomStudyState()
    }

    override fun onCleared() {
        clearStudy()
    }
}
