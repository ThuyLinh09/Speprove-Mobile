package com.example.speprove.presentation.screens.register

import android.util.Log
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.params.auth.RegisterParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.validation.ConfirmPasswordValidator
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val MAX_FULL_NAME_LENGTH = 56

@HiltViewModel
class RegisterVM @Inject constructor(
    private val authUseCase: AuthUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onFullNameChange(fullName: String) {
        _uiState.update { it.copy(fullName = fullName) }
        if (uiState.value.fullNameError != null) {
            validateFullName()
        }
    }

    fun onEmailChange(email: String){
        _uiState.update {
            it.copy(email = email)
        }
        if(uiState.value.emailError != null){
            validateEmail()
        }
    }
    fun onPasswordChange(password: String){
        _uiState.update {
            it.copy(password = password)
        }
        if(uiState.value.passwordError != null){
            validatePassword()
        }
        if (uiState.value.confirmPasswordError != null) {
            validateConfirmPassword()
        }
    }
    fun onConfirmPasswordChange(confirmPassword: String){
        _uiState.update {
            it.copy(confirmPassword = confirmPassword)
        }
        if(uiState.value.confirmPasswordError != null){
            validateConfirmPassword()
        }
    }
    fun register() {
        validateFullName()
        validateEmail()
        validatePassword()
        validateConfirmPassword()
        val state = uiState.value
        if (!state.isRegisterEnable) return

        val params = RegisterParams(
            email = state.email.trim(),
            fullName = state.fullName.trim(),
            password = state.password,
            confirmPassword = state.confirmPassword
        )
        submitRegistration {
            val cooldown = authUseCase.register(params).coerceAtLeast(0)
            state.copy(
                email = params.email,
                otpResendAvailableAt = SystemClock.elapsedRealtime() + cooldown * 1_000L
            )
        }
    }

    fun loginWithGoogle(idToken: String) {
        submitRegistration {
            authUseCase.loginWithGoogle(GoogleLoginParams(idToken))
            uiState.value.copy(signedInWithGoogle = true)
        }
    }

    fun googleSignInFailed() {
        _uiState.update {
            if (it.registerState == UiRequestState.Loading || it.registerState == UiRequestState.Success) it
            else it.copy(registerState = UiRequestState.Error(AppException.ExternalService))
        }
    }

    private fun submitRegistration(action: suspend () -> RegisterUiState) {
        val state = uiState.value.registerState
        if (state == UiRequestState.Loading || state == UiRequestState.Success) return
        _uiState.update { it.copy(registerState = UiRequestState.Loading) }
        viewModelScope.launch {
            try {
                _uiState.value = action().copy(registerState = UiRequestState.Success)
            } catch (e: CancellationException) {
                _uiState.update { it.copy(registerState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                _uiState.update { it.copy(registerState = UiRequestState.Error(e)) }
            } catch (e: Exception) {
                Log.e("RegisterVM", "Authentication request failed", e)
                _uiState.update { it.copy(registerState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
    }

    fun validateFullName() {
        _uiState.update { state ->
            val fullName = state.fullName.trim()
            val error = when {
                fullName.isEmpty() -> R.string.register_full_name_required
                fullName.length > MAX_FULL_NAME_LENGTH -> R.string.register_full_name_too_long
                else -> null
            }
            state.copy(fullNameError = error)
        }
    }

    fun validateEmail(){
        val error = EmailValidator().validate(uiState.value.email.trim())
        _uiState.update {
            it.copy(emailError = error)
        }
    }

    fun validatePassword(){
        _uiState.update {
            it.copy(passwordError = ErrorMessageProvider.passwordError(it.password))
        }
    }

    fun validateConfirmPassword(){
        val error = ConfirmPasswordValidator().validate(uiState.value.password, uiState.value.confirmPassword)
        _uiState.update {
            it.copy(confirmPasswordError = error)
        }
    }
}
