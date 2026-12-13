package com.example.speprove.presentation.screens.verify

import com.example.speprove.domain.params.auth.VerifyParams
import android.util.Log
import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class VerifyRegisterVM @Inject constructor(
    private val authUseCase: AuthUseCase,
    private val savedStateHandle: SavedStateHandle
): ViewModel() {
    private val _uiState = MutableStateFlow(VerifyUiState())
    val uiState: StateFlow<VerifyUiState> = _uiState.asStateFlow()

    fun onOtpChange(otp: String){
        _uiState.update {
            it.copy(otpText = otp)
        }
    }

    fun verify(){
        val state = uiState.value
        if (!state.canVerify) return
        _uiState.update { it.copy(verifyState = UiRequestState.Loading, resendState = UiRequestState.Idle) }
        viewModelScope.launch {

            try {
                authUseCase.verifyRegister(
                    VerifyParams(
                        email = state.email,
                        otp = state.otpText
                    )
                )

                _uiState.update {
                    it.copy(
                        verifyState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(verifyState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                _uiState.update {
                    it.copy(
                        verifyState = UiRequestState.Error(e)
                    )
                }
            } catch (e: Exception) {
                Log.e("VerifyRegisterVM", "Authentication request failed", e)
                _uiState.update { it.copy(verifyState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
    }

    fun setEmail(email: String, resendAvailableAt: Long) {
        if (uiState.value.email == email) return
        _uiState.update { it.copy(email = email) }
        startResendCountdown(savedStateHandle.get<Long>("otpResendDeadline") ?: resendAvailableAt)
    }

    fun resendOtp() {
        val state = uiState.value
        if (!state.canResend) return
        _uiState.update { it.copy(resendState = UiRequestState.Loading, verifyState = UiRequestState.Idle) }
        viewModelScope.launch {
            try {
                val seconds = authUseCase.resendRegisterOtp(state.email).coerceAtLeast(0)
                updateResendCooldown(seconds)
                _uiState.update { it.copy(otpText = "", resendState = UiRequestState.Success) }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(resendState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                if (e is AppException.TooManyRequests) {
                    e.retryAfterSeconds?.let(::updateResendCooldown)
                }
                _uiState.update { it.copy(resendState = UiRequestState.Error(e)) }
            } catch (e: Exception) {
                Log.e("VerifyRegisterVM", "Failed to resend registration OTP", e)
                _uiState.update { it.copy(resendState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
    }

    private fun updateResendCooldown(seconds: Int) {
        val deadline = SystemClock.elapsedRealtime() + seconds * 1_000L
        savedStateHandle["otpResendDeadline"] = deadline
        _uiState.update { it.copy(resendSeconds = seconds) }
        startResendCountdown(deadline)
    }

    private fun startResendCountdown(deadline: Long) {
        viewModelScope.launch {
            while (true) {
                val remainingMs = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _uiState.update { it.copy(resendSeconds = ((remainingMs + 999) / 1_000).toInt()) }
                if (remainingMs == 0L) break
                delay((remainingMs - 1) % 1_000 + 1)
            }
        }
    }
}
