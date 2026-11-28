package com.example.speprove.data.audio

import android.media.MediaPlayer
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
    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    fun play(path : String){
        release()
        _state.update {
            AudioPlayerState(
                url = path,
                isLoading = true
            )
        }
        val player = MediaPlayer()
        mediaPlayer = player
        player.apply {
            setDataSource(path)
            setOnPreparedListener {
                if (mediaPlayer !== it) return@setOnPreparedListener
                start()
                _state.update {
                    it.copy(
                        isPlaying = true,
                        isLoading = false,
                        duration = duration
                    )
                }
                startProgressUpdate()
            }

            setOnCompletionListener { completedPlayer ->
                if (mediaPlayer !== completedPlayer) return@setOnCompletionListener
                _state.update {
                    it.copy(
                        isPlaying = false,
                        currentPosition = it.duration
                    )
                }
            }
            
            setOnErrorListener { player, i, i1 ->
                if (mediaPlayer !== player) return@setOnErrorListener true
                progressJob?.cancel()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isLoading = false,
                        error = true
                    )
                }
                player.release()
                mediaPlayer = null
                true
            }

            prepareAsync()
        }
    }
    fun pause() {
        mediaPlayer?.pause()
        progressJob?.cancel()
        _state.update {
            it.copy(isPlaying = false)
        }
    }

    fun resume() {
        mediaPlayer?.start()
        _state.update {
            it.copy(isPlaying = true)
        }
        startProgressUpdate()
    }

    fun seekTo(position: Int) {
        mediaPlayer?.seekTo(position)
        _state.update {
            it.copy(currentPosition = position)
        }
    }


    fun stop() {
        progressJob?.cancel()
        mediaPlayer?.let {
            if(it.isPlaying){
                it.stop()
            }
            it.release()
        }

        mediaPlayer = null
        _state.value = AudioPlayerState()
    }

    fun release(){
        progressJob?.cancel()
        mediaPlayer?.release()
        mediaPlayer = null
        _state.value = AudioPlayerState()
    }
    private fun startProgressUpdate() {
        progressJob?.cancel()

        progressJob = CoroutineScope(Dispatchers.Main).launch {
            while (mediaPlayer?.isPlaying == true) {
                val position = mediaPlayer?.currentPosition ?: 0

                _state.update {
                    it.copy(
                        currentPosition = position
                    )
                }

                delay(100)
            }
        }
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
