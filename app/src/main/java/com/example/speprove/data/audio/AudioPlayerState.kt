package com.example.speprove.data.audio

data class AudioPlayerState(
    val url: String? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val currentPosition: Int = 0,
    val duration: Int = 0,
    val error: Boolean = false,
    val isComplete: Boolean = false
)
