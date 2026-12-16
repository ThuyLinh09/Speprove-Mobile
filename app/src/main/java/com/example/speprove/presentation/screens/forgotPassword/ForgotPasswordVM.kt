package com.example.speprove.presentation.screens.forgotPassword

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.ForgotPasswordParams
import com.example.speprove.domain.params.auth.OtpType
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.presentation.common.EmailRetryCountdown
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = ForgotPasswordVM.Factory::class)
class ForgotPasswordVM @AssistedInject constructor(
    private val authUseCase: AuthUseCase,
    @Assisted loginState: SavedStateHandle
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(loginState: SavedStateHandle): ForgotPasswordVM
    }

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()
    private val retry = EmailRetryCountdown(loginState, OtpType.FORGOT_PASSWORD, viewModelScope) { seconds ->
        _uiState.update { it.copy(retrySeconds = seconds) }
    }

    fun onEmailChange(email: String) {
        val current = uiState.value
        if (!current.canEdit || current.email == email) return
        val normalized = EmailValidator.normalize(email)
        val remaining = retry.watch(normalized)
        _uiState.update { state ->
            state.copy(
                email = email,
                emailError = state.emailError?.let { ErrorMessageProvider.emailError(normalized) },
                retrySeconds = remaining,
                forgotPasswordState = UiRequestState.Idle
            )
        }
    }

    fun validateEmail() {
        _uiState.update {
            it.copy(emailError = ErrorMessageProvider.emailError(it.normalizedEmail))
        }
    }

    fun send() {
        validateEmail()
        val state = uiState.value
        if (!state.canSend) return
        val email = state.normalizedEmail
        _uiState.update { it.copy(forgotPasswordState = UiRequestState.Loading) }
        viewModelScope.launch {
            try {
                val seconds = authUseCase.forgotPassword(ForgotPasswordParams(email))
                val deadline = retry.saveDeadline(email, seconds)
                _uiState.update {
                    it.copy(
                        email = email,
                        otpResendAvailableAt = deadline,
                        forgotPasswordState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(forgotPasswordState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                val seconds = (e as? AppException.TooManyRequests)?.retryAfterSeconds ?: 0
                if (seconds > 0) {
                    retry.saveDeadline(email, seconds)
                    val remaining = retry.watch(email)
                    _uiState.update { it.copy(forgotPasswordState = UiRequestState.Idle, retrySeconds = remaining) }
                } else {
                    _uiState.update { it.copy(forgotPasswordState = UiRequestState.Error(e)) }
                }
            } catch (e: Exception) {
                Log.e("ForgotPasswordVM", "Authentication request failed", e)
                _uiState.update { it.copy(forgotPasswordState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
    }

}
