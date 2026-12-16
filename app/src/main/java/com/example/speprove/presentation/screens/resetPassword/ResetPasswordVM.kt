package com.example.speprove.presentation.screens.resetPassword

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.ResetPasswordParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.countDownUntil
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val RESET_RETRY_AT = "resetPassword.retryAt"

@HiltViewModel(assistedFactory = ResetPasswordVM.Factory::class)
class ResetPasswordVM @AssistedInject constructor(
    private val authUseCase: AuthUseCase,
    @Assisted private val loginState: SavedStateHandle
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(loginState: SavedStateHandle): ResetPasswordVM
    }

    private val _uiState = MutableStateFlow(ResetPasswordUiState())
    val uiState = _uiState.asStateFlow()
    private var tokenExpiresAt = 0L
    private var timer: Job? = null

    fun resumeSession(expiresAt: Long) {
        tokenExpiresAt = expiresAt
        if (uiState.value.resetPasswordState == UiRequestState.Loading ||
            uiState.value.resetPasswordState == UiRequestState.Success
        ) return
        watchDeadlines()
    }

    fun pauseSession() {
        timer?.cancel()
    }

    private fun requireNewCode(retrySeconds: Int = 0) {
        _uiState.update {
            ResetPasswordUiState(
                requiresNewCode = true,
                retrySeconds = retrySeconds,
                resetUnconfirmed = it.resetUnconfirmed
            )
        }
    }

    private fun watchDeadlines() {
        timer?.cancel()
        val now = SystemClock.elapsedRealtime()
        val retryAt = loginState.get<Long>(RESET_RETRY_AT) ?: 0L
        val wait = (((retryAt - now).coerceAtLeast(0L) + 999) / 1_000).toInt()
        if (retryAt != 0L && wait == 0) loginState.remove<Long>(RESET_RETRY_AT)
        if (uiState.value.requiresNewCode || maxOf(now, retryAt) >= tokenExpiresAt) {
            requireNewCode(wait)
            if (wait == 0) return
        } else {
            _uiState.update { it.copy(retrySeconds = wait) }
        }
        timer = viewModelScope.launch {
            if (wait > 0) {
                countDownUntil(retryAt) { seconds ->
                    _uiState.update { it.copy(retrySeconds = seconds) }
                }
                loginState.remove<Long>(RESET_RETRY_AT)
            }
            if (!uiState.value.requiresNewCode) {
                delay(tokenExpiresAt - SystemClock.elapsedRealtime())
                requireNewCode()
            }
        }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update { state ->
            if (!state.canEdit || state.newPassword == value) return@update state
            state.copy(
                newPassword = value,
                newPasswordError = state.newPasswordError?.let { ErrorMessageProvider.passwordError(value) },
                confirmPasswordError = if (state.confirmPassword.isNotEmpty()) {
                    ErrorMessageProvider.confirmPasswordError(value, state.confirmPassword)
                } else state.confirmPasswordError,
                resetPasswordState = UiRequestState.Idle
            )
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { state ->
            if (!state.canEdit || state.confirmPassword == value) return@update state
            val wasMatching = state.confirmPassword.isNotEmpty() && state.confirmPassword == state.newPassword
            state.copy(
                confirmPassword = value,
                confirmPasswordError = if (state.confirmPasswordError != null || wasMatching) {
                    ErrorMessageProvider.confirmPasswordError(state.newPassword, value)
                } else null,
                resetPasswordState = UiRequestState.Idle
            )
        }
    }

    fun validateNewPassword() {
        _uiState.update {
            if (it.canEdit) it.copy(newPasswordError = ErrorMessageProvider.passwordError(it.newPassword)) else it
        }
    }

    fun validateConfirmPassword() {
        _uiState.update {
            if (!it.canEdit) return@update it
            it.copy(confirmPasswordError = ErrorMessageProvider.confirmPasswordError(it.newPassword, it.confirmPassword))
        }
    }

    fun resetPassword(resetToken: String) {
        if (!uiState.value.canEdit || uiState.value.retrySeconds > 0) return
        if (SystemClock.elapsedRealtime() >= tokenExpiresAt) {
            watchDeadlines()
            return
        }
        validateNewPassword()
        validateConfirmPassword()
        val state = uiState.value
        if (!state.canSubmit) return

        timer?.cancel()
        _uiState.update { it.copy(resetPasswordState = UiRequestState.Loading) }
        viewModelScope.launch {
            try {
                authUseCase.resetPassword(
                    ResetPasswordParams(
                        newPassword = state.newPassword,
                        confirmPassword = state.confirmPassword,
                        resetToken = resetToken
                    )
                )
                _uiState.value = ResetPasswordUiState(resetPasswordState = UiRequestState.Success)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                handleFailure(e)
            } catch (e: Exception) {
                Log.e("ResetPasswordVM", "Password reset failed", e)
                handleFailure(AppException.Unknow)
            }
        }
    }

    private fun handleFailure(error: AppException) {
        if (error == AppException.InvalidToken || error == AppException.TokenExpired) {
            requireNewCode()
            return
        }
        val seconds = (error as? AppException.TooManyRequests)?.retryAfterSeconds ?: 0
        if (seconds > 0) {
            loginState[RESET_RETRY_AT] = SystemClock.elapsedRealtime() + seconds * 1_000L
            _uiState.update { it.copy(resetPasswordState = UiRequestState.Idle) }
        } else {
            _uiState.update {
                it.copy(
                    resetPasswordState = UiRequestState.Error(error),
                    resetUnconfirmed = it.resetUnconfirmed || error.isResetResultUncertain()
                )
            }
        }
        watchDeadlines()
    }
}
