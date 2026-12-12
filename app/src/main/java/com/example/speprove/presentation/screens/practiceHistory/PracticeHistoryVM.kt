package com.example.speprove.presentation.screens.practiceHistory

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.pagination.PageResult
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import com.example.speprove.presentation.screens.practice.AudioState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PracticeHistoryVM @Inject constructor(
    private val attemptUseCase: AttemptUseCase,
    private val mainAudioPlayer: AudioPlayer,
    private val wordAudioPlayer: AudioPlayer
    ): ViewModel() {
    private val _uiState = MutableStateFlow(PracticeHistoryUiState())
    val uiState: StateFlow<PracticeHistoryUiState> = _uiState.asStateFlow()
    val wordAudioPlayerState = wordAudioPlayer.state
    private val historyPager = PagedListStateHolder<Attempt, String>(
        scope = viewModelScope,
        initialFilter = "",
        itemKey = Attempt::id,
        pageSize = 12,
        loadPage = { request ->
            val result = attemptUseCase.getListAttempt(request.filter, request.page, request.limit)
            val pagination = result.pagination
            PageResult(result.items, pagination.page, pagination.total, pagination.hasNext)
        }
    )
    val history = historyPager.state
    private var detailJob: Job? = null
    private var wordAudioJob: Job? = null
    private var selectedWord: Pair<String, Int>? = null
    init {
        viewModelScope.launch {
            mainAudioPlayer.state.collect { audioPlayerState ->
                _uiState.update {
                    it.copy(
                        audioPlayerState = audioPlayerState,
                        recordedPlaybackErrorUrl = audioPlayerState.url.takeIf { audioPlayerState.error }
                            ?: it.recordedPlaybackErrorUrl,
                        audioState = when {
                            audioPlayerState.error -> AudioState.IDLE
                            audioPlayerState.isPlaying -> AudioState.PLAYING_RECORD
                            else -> it.audioState
                        }
                    )
                }
            }
        }
        viewModelScope.launch {
            history.collect { page ->
                if (page.isLoading || page.error != null) return@collect
                val state = _uiState.value
                val detail = state.selectedAttempt?.takeIf { it.id == state.expandedId } ?: return@collect
                val summary = page.items.firstOrNull { it.id == detail.id } ?: return@collect
                if (detail.isAwaitingGrade && !summary.isAwaitingGrade && detailJob?.isActive != true) {
                    loadAttemptDetail(detail.id, quietly = true)
                }
            }
        }
    }

    fun loadHistory(forecastQuestionId: String) {
        if (forecastQuestionId == history.value.filter) return
        detailJob?.cancel()
        stopAllAudio()
        _uiState.update {
            it.copy(selectedAttempt = null, expandedId = null, attemptDetailState = UiRequestState.Idle)
        }
        historyPager.setFilter(forecastQuestionId)
    }

    fun refreshHistory() {
        val page = history.value
        if (page.filter.isNotBlank() && !page.isLoading) historyPager.refreshLoadedPages()
    }

    fun loadMoreHistory() = historyPager.loadMore()

    suspend fun pollPendingAttempts() {
        while (true) {
            delay(5_000)
            val page = history.value
            if (page.isLoading || page.isLoadingMore) continue
            val openPendingId = expandedPendingAttemptId()
            for (pending in page.items.filter { it.isAwaitingGrade || it.id == openPendingId }) {
                if (!canPollAttempt(page.filter, pending.id)) continue
                try {
                    val attempt = attemptUseCase.getAttemptDetail(pending.id)
                    currentCoroutineContext().ensureActive()
                    val gradeChanged = !attempt.isAwaitingGrade ||
                        (pending.isAwaitingGrade && attempt.status != pending.status)
                    if (gradeChanged && canPollAttempt(page.filter, pending.id)) {
                        applyAttemptDetail(attempt)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    currentCoroutineContext().ensureActive()
                    Log.d("PracticeHistoryVM", "Pending attempt refresh failed", e)
                }
            }
        }
    }

    private fun canPollAttempt(forecastQuestionId: String, id: String): Boolean {
        val page = history.value
        val openPendingId = expandedPendingAttemptId()
        return page.filter == forecastQuestionId && !page.isLoading && !page.isLoadingMore &&
            page.items.any { it.id == id && (it.isAwaitingGrade || it.id == openPendingId) } &&
            !(_uiState.value.expandedId == id && detailJob?.isActive == true)
    }

    private fun expandedPendingAttemptId(): String? {
        val state = _uiState.value
        return state.selectedAttempt?.takeIf { it.id == state.expandedId && it.isAwaitingGrade }?.id
    }

    fun expandItem(resultId: String) {
        detailJob?.cancel()
        stopAllAudio()
        val isCollapsing = _uiState.value.expandedId == resultId
        _uiState.update { state ->
            state.copy(
                expandedId = if (isCollapsing) null else resultId,
                attemptDetailState = if (isCollapsing) UiRequestState.Idle else state.attemptDetailState
            )
        }
        if (!isCollapsing) getAttemptDetail(resultId)
    }

    fun getAttemptDetail(id: String) = loadAttemptDetail(id, quietly = false)

    private fun loadAttemptDetail(id: String, quietly: Boolean) {
        if (_uiState.value.expandedId != id) return
        val cached = _uiState.value.selectedAttempt
        if (!quietly && cached?.id == id && !cached.isAwaitingGrade) {
            _uiState.update { it.copy(attemptDetailState = UiRequestState.Success) }
            return
        }
        detailJob?.cancel()
        if (!quietly) stopAllAudio()
        detailJob = viewModelScope.launch {
            if (!quietly) {
                _uiState.update { it.copy(selectedAttempt = null, attemptDetailState = UiRequestState.Loading) }
            }

            try {
                val attempt = attemptUseCase.getAttemptDetail(id)
                ensureActive()
                applyAttemptDetail(attempt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                if (!quietly) {
                    _uiState.update {
                        it.copy(attemptDetailState = UiRequestState.Error(e as? AppException ?: AppException.Unknow))
                    }
                }
            }
        }
    }

    private fun applyAttemptDetail(attempt: Attempt) {
        _uiState.update { state ->
            if (state.expandedId == attempt.id) {
                state.copy(selectedAttempt = attempt, attemptDetailState = UiRequestState.Success)
            } else state
        }
        historyPager.updateItem(attempt.id) { summary ->
            if (summary.updatedAt > attempt.updatedAt) summary else summary.copy(
                status = attempt.status,
                scores = attempt.scores,
                transcriptPreview = attempt.transcriptPreview,
                updatedAt = attempt.updatedAt
            )
        }
    }

    fun toggleRecordedAudio() {
        val audioUrl = selectedRecordingUrl() ?: return
        val playerState = mainAudioPlayer.state.value
        val isCurrent = playerState.url == audioUrl
        if (isCurrent && playerState.isLoading) return

        runRecordedAudioAction(audioUrl) {
            when {
                !isCurrent || playerState.error || _uiState.value.recordedPlaybackErrorUrl == audioUrl -> {
                    playRecording(audioUrl)
                }
                playerState.isPlaying -> {
                    mainAudioPlayer.pause()
                    _uiState.update { it.copy(audioState = AudioState.PAUSED_RECORD) }
                }
                playerState.currentPosition < playerState.duration -> {
                    mainAudioPlayer.resume()
                    _uiState.update { it.copy(audioState = AudioState.PLAYING_RECORD) }
                }
                else -> playRecording(audioUrl)
            }
        }
    }

    private fun playRecording(audioUrl: String) {
        _uiState.update { it.copy(recordedPlaybackErrorUrl = null) }
        wordAudioPlayer.release()
        mainAudioPlayer.play(path = audioUrl)
        _uiState.update { it.copy(audioState = AudioState.PLAYING_RECORD) }
    }

    fun seekRecordedAudio(position: Int) {
        val audioUrl = selectedRecordingUrl() ?: return
        if (mainAudioPlayer.state.value.url != audioUrl) return
        runRecordedAudioAction(audioUrl) { mainAudioPlayer.seekTo(position) }
    }

    private fun selectedRecordingUrl(): String? {
        val state = _uiState.value
        return state.selectedAttempt?.takeIf { it.id == state.expandedId }?.audioUrl?.takeIf { it.isNotBlank() }
    }

    private inline fun runRecordedAudioAction(audioUrl: String, action: () -> Unit) {
        try {
            action()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("PracticeHistoryVM", "Recording playback failed", e)
            mainAudioPlayer.release()
            _uiState.update {
                it.copy(audioState = AudioState.IDLE, recordedPlaybackErrorUrl = audioUrl)
            }
        }
    }

    override fun onCleared() {
        mainAudioPlayer.release()
        wordAudioPlayer.release()
        super.onCleared()
    }

    fun getWordAudio(id: String, wordIndex: Int){
        if (_uiState.value.selectedAttempt?.id != id || _uiState.value.expandedId != id) return
        val key = id to wordIndex
        if (selectedWord == key &&
            (wordAudioJob?.isActive == true || _uiState.value.expectedAudioState == UiRequestState.Success)
        ) return
        wordAudioJob?.cancel()
        wordAudioPlayer.release()
        selectedWord = key
        _uiState.update {
            it.copy(expectedAudioUrl = null, expectedAudioState = UiRequestState.Loading, spokenAudioState = UiRequestState.Idle)
        }
        wordAudioJob = viewModelScope.launch {
            try {
                val audioUrl = attemptUseCase.getWordAudio(id, wordIndex, "6a39327951e4e740bc28e90f")
                ensureActive()
                if (audioUrl.isNullOrBlank()) throw AppException.InvalidServerResponse
                _uiState.update {
                    it.copy(
                        expectedAudioUrl = audioUrl,
                        expectedAudioState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                Log.e("PracticeHistoryVM", "Word audio request failed", e)
                _uiState.update {
                    it.copy(expectedAudioState = UiRequestState.Error(e as? AppException ?: AppException.Unknow))
                }
            }
        }
    }

    fun playExpectedAudio(){
        val url = _uiState.value.expectedAudioUrl ?: return
        try {
            pauseMainAudio()
            wordAudioPlayer.release()
            wordAudioPlayer.play(path = url)
            _uiState.update { it.copy(expectedAudioState = UiRequestState.Success) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            wordAudioPlayer.release()
            Log.e("PracticeHistoryVM", "Expected audio playback failed", e)
            _uiState.update { it.copy(expectedAudioState = UiRequestState.Error(AppException.Unknow)) }
        }
    }

    fun playSpokenAudio(
        startTime: Double,
        endTime: Double
    ) {
        if (startTime < 0 || endTime <= startTime) return
        val audioUrl = _uiState.value.selectedAttempt?.audioUrl ?: return
        try {
            pauseMainAudio()
            wordAudioPlayer.release()
            wordAudioPlayer.playSegment(path = audioUrl, startTime = startTime, endTime = endTime)
            _uiState.update { it.copy(spokenAudioState = UiRequestState.Success) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            wordAudioPlayer.release()
            Log.e("PracticeHistoryVM", "Spoken audio playback failed", e)
            _uiState.update { it.copy(spokenAudioState = UiRequestState.Error(AppException.Unknow)) }
        }
    }

    fun retryExpectedAudio() {
        if (_uiState.value.expectedAudioUrl != null) playExpectedAudio()
        else selectedWord?.let { (id, index) -> getWordAudio(id, index) }
    }

    fun stopWordAudio() {
        wordAudioJob?.cancel()
        selectedWord = null
        wordAudioPlayer.release()
        _uiState.update {
            it.copy(expectedAudioUrl = null, expectedAudioState = UiRequestState.Idle, spokenAudioState = UiRequestState.Idle)
        }
    }

    fun stopAllAudio(clearWordSelection: Boolean = true) {
        mainAudioPlayer.release()
        if (clearWordSelection) stopWordAudio() else wordAudioPlayer.release()
        _uiState.update {
            it.copy(
                audioState = AudioState.IDLE,
                recordedPlaybackErrorUrl = if (clearWordSelection) null else it.recordedPlaybackErrorUrl
            )
        }
    }

    private fun pauseMainAudio() {
        val state = mainAudioPlayer.state.value
        if (state.isLoading || state.error) mainAudioPlayer.release()
        else if (state.isPlaying) mainAudioPlayer.pause()
        _uiState.update { it.copy(audioState = AudioState.PAUSED_RECORD) }
    }
}

private val Attempt.isAwaitingGrade: Boolean get() = status == 0 || status == 1
