package com.example.speprove.presentation.screens.mockTest

import android.os.SystemClock
import com.example.speprove.presentation.common.config.MIN_RECORDING_SECONDS
import com.example.speprove.presentation.common.config.speakingTimeSeconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PREP_SECONDS = 60
private const val TRANSITION_SECONDS = 3

internal class MockTestAnswerTimer(
    private val scope: CoroutineScope,
    private val isResumed: () -> Boolean,
    private val onProgress: (MockTestPhase, Int, Int) -> Unit,
    private val onExpired: (Boolean) -> Unit
) {
    private data class Deadlines(
        val preparationEndsAt: Long,
        val speakingStartsAt: Long,
        val speakingEndsAt: Long
    )

    private var deadlines: Deadlines? = null
    private var timerJob: Job? = null
    private var recordingStartedAt: Long? = null
    private var recordedMillis = 0L
    var recordingPaused = false
        private set

    val isRecording: Boolean get() = recordingStartedAt != null
    val hasRecording: Boolean get() = isRecording || recordingPaused
    val expired: Boolean get() = deadlines?.let { SystemClock.elapsedRealtime() >= it.speakingEndsAt } == true
    val canRecord: Boolean get() = deadlines != null && !expired && !isRecording
    val canSubmitEarly: Boolean
        get() = isRecording && recordedSeconds(SystemClock.elapsedRealtime()) >= MIN_RECORDING_SECONDS

    fun start(part: Int, includePreparationAndTransition: Boolean = true) {
        val now = SystemClock.elapsedRealtime()
        val preparation = if (includePreparationAndTransition && part == 2) PREP_SECONDS else 0
        val transition = if (includePreparationAndTransition) TRANSITION_SECONDS else 0
        val preparationEndsAt = now + preparation * 1_000L
        val speakingStartsAt = preparationEndsAt + transition * 1_000L
        val speakingSeconds = speakingTimeSeconds(part)
        deadlines = Deadlines(preparationEndsAt, speakingStartsAt, speakingStartsAt + speakingSeconds * 1_000L)
        runTimer(confirmIfExpired = false)
    }

    fun resume() = runTimer(confirmIfExpired = true)

    fun stopForReplay(): Boolean {
        val timing = deadlines ?: return false
        val now = SystemClock.elapsedRealtime()
        if (now < timing.preparationEndsAt || now >= timing.speakingStartsAt) return false
        stop()
        return true
    }

    fun pause() {
        timerJob?.cancel()
        timerJob = null
    }

    fun stop() {
        pause()
        deadlines = null
    }

    private fun runTimer(confirmIfExpired: Boolean) {
        pause()
        val timing = deadlines ?: return
        if (!tick(timing, confirmIfExpired)) return
        timerJob = scope.launch {
            while (true) {
                delay(250)
                if (!tick(timing, confirmIfExpired = false)) break
            }
        }
    }

    private fun tick(timing: Deadlines, confirmIfExpired: Boolean): Boolean {
        if (!isResumed()) return false
        val now = SystemClock.elapsedRealtime()
        val (phase, deadline) = when {
            now < timing.preparationEndsAt -> MockTestPhase.PREP to timing.preparationEndsAt
            now < timing.speakingStartsAt -> MockTestPhase.TRANSITION to timing.speakingStartsAt
            now < timing.speakingEndsAt -> MockTestPhase.USER_SPEAKING to timing.speakingEndsAt
            else -> {
                onExpired(confirmIfExpired)
                return false
            }
        }
        onProgress(phase, ((deadline - now + 999) / 1_000).toInt(), recordedSeconds(now))
        return true
    }

    fun onRecordingStarted() {
        recordingStartedAt = SystemClock.elapsedRealtime()
        recordingPaused = false
    }

    fun onRecordingPaused() {
        val startedAt = recordingStartedAt ?: return
        recordedMillis += SystemClock.elapsedRealtime() - startedAt
        recordingStartedAt = null
        recordingPaused = true
    }

    fun clearRecording() {
        recordingStartedAt = null
        recordedMillis = 0L
        recordingPaused = false
    }

    private fun recordedSeconds(now: Long): Int {
        val current = recordingStartedAt?.let { now - it } ?: 0L
        return ((recordedMillis + current) / 1_000).toInt()
    }
}
