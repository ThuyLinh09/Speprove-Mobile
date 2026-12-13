package com.example.speprove.data.audio

import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

class AudioPlayer @Inject constructor() {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var playWhenPrepared = true
    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    fun play(path: String) {
        release()
        _state.update {
            AudioPlayerState(
                url = path,
                isLoading = true
            )
        }
        val player = MediaPlayer()
        mediaPlayer = player
        try {
            player.apply {
                setDataSource(path)
                setOnPreparedListener { preparedPlayer ->
                    if (mediaPlayer !== preparedPlayer) return@setOnPreparedListener
                    try {
                        val preparedDuration = preparedPlayer.duration
                        if (playWhenPrepared) preparedPlayer.start()
                        _state.update {
                            it.copy(isPlaying = playWhenPrepared, isLoading = false, duration = preparedDuration)
                        }
                        if (playWhenPrepared) startProgressUpdate()
                    } catch (e: Exception) {
                        playbackFailed(preparedPlayer, e)
                    }
                }

                setOnCompletionListener { completedPlayer ->
                    if (mediaPlayer !== completedPlayer) return@setOnCompletionListener
                    progressJob?.cancel()
                    _state.update {
                        it.copy(isPlaying = false, currentPosition = it.duration, isComplete = true)
                    }
                }

                setOnErrorListener { failedPlayer, what, extra ->
                    if (mediaPlayer !== failedPlayer) return@setOnErrorListener true
                    Log.w("AudioPlayer", "Playback failed: $what/$extra")
                    playbackFailed(failedPlayer)
                    true
                }

                prepareAsync()
            }
        } catch (e: Exception) {
            playbackFailed(player, e)
            throw e
        }
    }
    fun pause() {
        val player = mediaPlayer ?: return
        playWhenPrepared = false
        if (!_state.value.isPlaying) return
        try {
            player.pause()
            progressJob?.cancel()
            _state.update { it.copy(isPlaying = false) }
        } catch (error: IllegalStateException) {
            playbackFailed(player, error)
        }
    }

    fun resume() {
        val player = mediaPlayer ?: return
        playWhenPrepared = true
        if (_state.value.isLoading || _state.value.error) return
        try {
            player.start()
            _state.update { it.copy(isPlaying = true, isComplete = false) }
            startProgressUpdate()
        } catch (error: IllegalStateException) {
            playbackFailed(player, error)
        }
    }

    fun seekTo(position: Int) {
        val player = mediaPlayer ?: return
        val current = _state.value
        if (current.isLoading || current.error || current.duration <= 0) return
        val target = position.coerceIn(0, current.duration)
        player.seekTo(target)
        _state.update {
            it.copy(currentPosition = target)
        }
    }


    fun stop() {
        release()
    }

    fun release() {
        playWhenPrepared = true
        progressJob?.cancel()
        progressJob = null
        val player = mediaPlayer
        mediaPlayer = null
        _state.value = AudioPlayerState()
        runCatching { player?.release() }.onFailure {
            Log.w("AudioPlayer", "Failed to release player", it)
        }
    }
    private fun startProgressUpdate() {
        progressJob?.cancel()
        val player = mediaPlayer ?: return

        progressJob = CoroutineScope(Dispatchers.Main).launch {
            try {
                while (mediaPlayer === player && player.isPlaying) {
                    val position = player.currentPosition
                    _state.update { it.copy(currentPosition = position) }
                    delay(100)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                playbackFailed(player, e)
            }
        }
    }

    private fun playbackFailed(player: MediaPlayer, error: Exception? = null) {
        if (mediaPlayer !== player) return
        if (error != null) Log.e("AudioPlayer", "Audio playback failed", error)
        progressJob?.cancel()
        progressJob = null
        mediaPlayer = null
        runCatching { player.release() }.onFailure {
            Log.w("AudioPlayer", "Failed to release failed player", it)
        }
        _state.update { it.copy(isPlaying = false, isLoading = false, error = true) }
    }

    fun playSegment(
        path: String,
        startTime: Double,
        endTime: Double
    ) {
        if (startTime < 0 || endTime <= startTime) return

        release()
        _state.value = AudioPlayerState(url = path, isLoading = true)

        val player = MediaPlayer()
        mediaPlayer = player
        player.apply {
            setDataSource(path)

            setOnPreparedListener { player ->
                if (mediaPlayer !== player) return@setOnPreparedListener
                val startPosition = (startTime * 1000 - 100).toInt().coerceAtLeast(0)
                val endPosition = (endTime * 1000).toInt()

                player.seekTo(startPosition)
                player.start()
                _state.update {
                    it.copy(isLoading = false, isPlaying = true, duration = player.duration)
                }

                progressJob = CoroutineScope(Dispatchers.Main).launch {
                    while (player.isPlaying) {
                        if (player.currentPosition >= endPosition) {
                            player.pause()
                            player.seekTo(endPosition)
                            _state.update { it.copy(isPlaying = false, currentPosition = endPosition) }
                            break
                        }
                        _state.update { it.copy(currentPosition = player.currentPosition) }
                        delay(50)
                    }
                }
            }

            setOnCompletionListener { completedPlayer ->
                if (mediaPlayer !== completedPlayer) return@setOnCompletionListener
                release()
                mediaPlayer = null
            }

            setOnErrorListener { player, _, _ ->
                if (mediaPlayer !== player) return@setOnErrorListener true
                progressJob?.cancel()
                _state.update { it.copy(isLoading = false, isPlaying = false, error = true) }
                player.release()
                mediaPlayer = null
                true
            }

            prepareAsync()
        }
    }
}
