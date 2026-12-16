package com.example.speprove.data.audio

import java.io.File

internal enum class RecordingPlayback { STARTED, RESUMED, PAUSED, LOADING }

internal fun File.isUsableRecording(): Boolean = isFile && canRead() && length() > 0L

internal fun AudioPlayer.toggleRecording(file: File): RecordingPlayback {
    val path = file.absolutePath
    val current = state.value
    if (current.url == path) {
        if (current.isLoading) return RecordingPlayback.LOADING
        if (current.isPlaying) {
            pause()
            return RecordingPlayback.PAUSED
        }
        if (!current.error && current.currentPosition < current.duration) {
            resume()
            return RecordingPlayback.RESUMED
        }
    }
    play(path)
    return RecordingPlayback.STARTED
}

internal fun AudioPlayer.seekRecording(file: File?, position: Int) {
    if (file != null && state.value.url == file.absolutePath) seekTo(position)
}
