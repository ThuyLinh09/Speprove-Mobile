package com.example.speprove.presentation.common

import android.os.SystemClock
import com.example.speprove.domain.exception.AppException
import kotlinx.coroutines.delay

sealed interface UiRequestState {
    data object Idle : UiRequestState
    data object Loading : UiRequestState
    data object Success : UiRequestState
    data class Error(val exception: AppException) : UiRequestState
}

val UiRequestState.recordingRejection: AppException.RecordingRejected?
    get() = (this as? UiRequestState.Error)?.exception as? AppException.RecordingRejected

internal suspend inline fun countDownUntil(deadline: Long, onTick: (Int) -> Unit) {
    var remaining = deadline - SystemClock.elapsedRealtime()
    while (remaining > 0L) {
        delay((remaining - 1) % 1_000 + 1)
        remaining = deadline - SystemClock.elapsedRealtime()
        if (remaining > 0L) onTick(((remaining + 999) / 1_000).toInt())
    }
    onTick(0)
}
