package com.example.speprove.presentation.common.utils

import com.example.speprove.data.audio.AudioPlayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val SAMPLE_START_TIMEOUT_MS = 15_000L

internal suspend fun AudioPlayer.playVoiceSample(
    loadUrl: suspend () -> String,
    onStarted: () -> Unit
): Boolean {
    try {
        val started = withTimeoutOrNull(SAMPLE_START_TIMEOUT_MS) {
            val url = loadUrl()
            currentCoroutineContext().ensureActive()
            play(url)
            state.first { it.isPlaying || it.isComplete || it.error }
        } ?: return false
        if (started.error) return false
        onStarted()
        return started.isComplete || !state.first { it.isComplete || it.error }.error
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        currentCoroutineContext().ensureActive()
        return false
    }
}
