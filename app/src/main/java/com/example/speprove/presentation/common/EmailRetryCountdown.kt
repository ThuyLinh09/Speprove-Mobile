package com.example.speprove.presentation.common

import android.os.Bundle
import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import com.example.speprove.domain.exception.AppException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class EmailRetryCountdown(
    private val loginState: SavedStateHandle,
    action: Action,
    private val scope: CoroutineScope,
    private val onTick: (Int) -> Unit
) {
    enum class Action { LOGIN, REGISTER, FORGOT_PASSWORD }

    private val key = "emailRetry.${action.name}"
    private var timer: Job? = null

    fun handleFailure(error: AppException, requestEmail: String?, currentEmail: String): UiRequestState {
        val seconds = (error as? AppException.TooManyRequests)?.retryAfterSeconds ?: 0
        if (requestEmail == null || seconds <= 0) return UiRequestState.Error(error)

        saveDeadline(requestEmail, seconds)
        if (requestEmail == currentEmail) onTick(watch(currentEmail))
        return UiRequestState.Idle
    }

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
