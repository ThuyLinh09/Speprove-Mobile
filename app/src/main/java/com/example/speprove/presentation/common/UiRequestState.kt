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

internal suspend inline fun countDownRetry(seconds: Int, onTick: (Int) -> Unit) {
    val deadline = SystemClock.elapsedRealtime() + seconds * 1_000L
    var remaining = seconds * 1_000L
    while (remaining > 0L) {
        delay((remaining - 1) % 1_000 + 1)
        remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        onTick(((remaining + 999) / 1_000).toInt())
    }
}
