package com.example.speprove.presentation.screens.verify

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.OtpType
import com.example.speprove.domain.params.auth.ResendOtpParams
import com.example.speprove.domain.params.auth.VerifyParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val RESET_TOKEN_LIFETIME_MS = 5 * 60_000L

@HiltViewModel
class VerifyVM @Inject constructor(
    private val authUseCase: AuthUseCase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private enum class Action(val deadlineKey: String) {
        VERIFY("otpVerifyDeadline"),
        RESEND("otpResendDeadline")
    }

    private val _uiState = MutableStateFlow(VerifyUiState())
    val uiState: StateFlow<VerifyUiState> = _uiState.asStateFlow()

    var resetToken: String? = null
        private set
    var resetTokenExpiresAt: Long = 0L
        private set

    fun clearResetToken() {
        resetToken = null
        resetTokenExpiresAt = 0L
    }

    fun initialize(email: String, type: OtpType, resendAvailableAt: Long) {
        if (uiState.value.email.isNotEmpty()) return
        _uiState.value = VerifyUiState(email = email, type = type)
        startCountdown(Action.RESEND, savedStateHandle[Action.RESEND.deadlineKey] ?: resendAvailableAt)
        startCountdown(Action.VERIFY, savedStateHandle[Action.VERIFY.deadlineKey] ?: 0L)
    }

    fun onOtpChange(otp: String) {
        _uiState.update {
            if (!it.canEdit || otp == it.otpText) it
            else it.copy(otpText = otp, requestState = UiRequestState.Idle, otpResent = false)
        }
    }

    fun verify() {
        val state = uiState.value
        if (!state.canVerify) return
        submit(Action.VERIFY) {
            val params = VerifyParams(email = state.email, otp = state.otpText)
            when (state.type) {
                OtpType.REGISTER -> authUseCase.verifyRegister(params)
                OtpType.FORGOT_PASSWORD -> {
                    resetToken = authUseCase.verifyForgotPassword(params)
                    resetTokenExpiresAt = SystemClock.elapsedRealtime() + RESET_TOKEN_LIFETIME_MS
                }
            }
            _uiState.update { it.copy(otpText = "", requestState = UiRequestState.Success) }
        }
    }

    fun resendOtp() {
        val state = uiState.value
        if (!state.canResend) return
        submit(Action.RESEND) {
            val seconds = authUseCase.resendOtp(ResendOtpParams(state.email, state.type))
            startCountdown(Action.RESEND, SystemClock.elapsedRealtime() + seconds.coerceAtLeast(0) * 1_000L)
            _uiState.update {
                it.copy(otpText = "", requestState = UiRequestState.Idle, otpResent = true)
            }
        }
    }

    private fun submit(action: Action, request: suspend () -> Unit) {
        _uiState.update { it.copy(requestState = UiRequestState.Loading, otpResent = false) }
        viewModelScope.launch {
            try {
                request()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(requestState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                val seconds = (e as? AppException.TooManyRequests)?.retryAfterSeconds ?: 0
                if (seconds > 0) {
                    startCountdown(action, SystemClock.elapsedRealtime() + seconds * 1_000L)
                    _uiState.update { it.copy(requestState = UiRequestState.Idle) }
                } else {
                    _uiState.update { it.copy(requestState = UiRequestState.Error(e)) }
                }
            } catch (e: Exception) {
                Log.e("VerifyVM", "OTP request failed", e)
                _uiState.update { it.copy(requestState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
    }

    private fun startCountdown(action: Action, deadline: Long) {
        savedStateHandle[action.deadlineKey] = deadline
        viewModelScope.launch {
            while (true) {
                val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                val seconds = ((remaining + 999) / 1_000).toInt()
                _uiState.update {
                    when (action) {
                        Action.VERIFY -> it.copy(verifySeconds = seconds)
                        Action.RESEND -> it.copy(resendSeconds = seconds)
                    }
                }
                if (remaining == 0L) break
                delay((remaining - 1) % 1_000 + 1)
            }
        }
    }
}
