package com.example.speprove.presentation.common

import android.os.Bundle
import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import com.example.speprove.domain.params.auth.OtpType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class EmailRetryCountdown(
    private val loginState: SavedStateHandle,
    type: OtpType,
    private val scope: CoroutineScope,
    private val onTick: (Int) -> Unit
) {
    private val key = "emailRetry.${type.name}"
    private var timer: Job? = null

    fun saveDeadline(email: String, seconds: Int): Long {
        val now = SystemClock.elapsedRealtime()
        val deadline = now + seconds.coerceAtLeast(0) * 1_000L
        val deadlines = loginState.get<Bundle>(key) ?: Bundle()
        deadlines.keySet().filter { deadlines.getLong(it) <= now }.forEach { deadlines.remove(it) }
        if (seconds > 0) deadlines.putLong(email, deadline)
        loginState[key] = deadlines
        return deadline
    }

    fun watch(email: String): Int {
        timer?.cancel()
        val deadline = loginState.get<Bundle>(key)?.getLong(email) ?: return 0
        timer = scope.launch { countDownUntil(deadline, onTick) }
        val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        return ((remaining + 999) / 1_000).toInt()
    }
}
