package com.example.speprove.presentation.screens.leaderboard

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LeaderboardVM @Inject constructor(
    private val savedState: SavedStateHandle,
    private val attemptUseCase: AttemptUseCase,
    private val player: AudioPlayer
) : ViewModel() {
    private val questionId = checkNotNull(savedState.get<String>("questionId"))
    private val _uiState = MutableStateFlow(LeaderboardUiState(savedState["band"] ?: 6))
    val uiState = _uiState.asStateFlow()
    val playback = player.state
    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun selectBand(band: Int) {
        if (band !in 6..8 || band == uiState.value.band) return
        savedState["band"] = band
        load(LeaderboardUiState(band))
    }

    fun refresh() = load(LeaderboardUiState(uiState.value.band, entries = uiState.value.entries))

    private fun load(state: LeaderboardUiState) {
        loadJob?.cancel()
        stopPlayback()
        _uiState.value = state
        loadJob = viewModelScope.launch {
            try {
                val entries = attemptUseCase.getLeaderboard(questionId, state.band)
                ensureActive()
                _uiState.value = state.copy(entries = entries, request = UiRequestState.Success)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                _uiState.value = state.copy(
                    entries = emptyList(),
                    request = UiRequestState.Error(error as? AppException ?: AppException.Unknow)
                )
            }
        }
    }

    fun toggleEntry(id: String) {
        if (uiState.value.request != UiRequestState.Success) return
        stopPlayback()
        _uiState.update { it.copy(expandedId = if (it.expandedId == id) null else id, playbackErrorUrl = null) }
    }

    fun togglePlayback() {
        val state = uiState.value
        val url = state.entries.firstOrNull { it.id == state.expandedId }?.audioUrl ?: return
        val current = playback.value
        when {
            current.isLoading -> return
            current.isPlaying -> player.pause()
            current.url == url && !current.error && current.currentPosition < current.duration -> player.resume()
            else -> try {
                _uiState.update { it.copy(playbackErrorUrl = null) }
                player.play(url)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                player.release()
                _uiState.update { it.copy(playbackErrorUrl = url) }
            }
        }
    }

    fun seekTo(position: Int) = player.seekTo(position)
    fun stopPlayback() = player.release()

    override fun onCleared() = stopPlayback()
}
