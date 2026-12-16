package com.example.speprove.presentation.screens.forgotPassword

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.ForgotPasswordParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForgotPasswordVM @Inject constructor(
    private val authUseCase: AuthUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onEmailChange(email: String){
        _uiState.update {
            it.copy(email = email)
        }
        if(uiState.value.emailError != null){
            validateEmail()
        }
    }

    fun send() {
        val state = uiState.value
        if (!state.isSendEnable || state.forgotPasswordState == UiRequestState.Loading ||
            state.forgotPasswordState == UiRequestState.Success
        ) return
        val email = EmailValidator.normalize(state.email)
        _uiState.update { it.copy(forgotPasswordState = UiRequestState.Loading) }
        viewModelScope.launch {
            try {
                val seconds = authUseCase.forgotPassword(ForgotPasswordParams(email)).coerceAtLeast(0)
                _uiState.update {
                    it.copy(
                        email = email,
                        otpResendAvailableAt = SystemClock.elapsedRealtime() + seconds * 1_000L,
                        forgotPasswordState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(forgotPasswordState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                _uiState.update {
                    it.copy(
                        forgotPasswordState = UiRequestState.Error(e)
                    )
                }
            } catch (e: Exception) {
                Log.e("ForgotPasswordVM", "Authentication request failed", e)
                _uiState.update { it.copy(forgotPasswordState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
    }

    fun validateEmail(){
        val error = EmailValidator().validate(uiState.value.email)
        _uiState.update {
            it.copy(emailError = error)
        }
    }
}
