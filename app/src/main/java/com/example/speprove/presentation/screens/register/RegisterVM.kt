package com.example.speprove.presentation.screens.register

import com.example.speprove.domain.params.auth.RegisterParams
import android.util.Log
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.validation.ConfirmPasswordValidator
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.domain.validation.PasswordValidator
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
private const val MAX_PASSWORD_BYTES = 72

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
        val requestState = uiState.value.registerState
        if (requestState == UiRequestState.Loading || requestState == UiRequestState.Success) return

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
        _uiState.update { it.copy(registerState = UiRequestState.Loading) }
        viewModelScope.launch {
            try {
                val cooldownSeconds = authUseCase.register(params).coerceAtLeast(0)

                _uiState.update {
                    it.copy(
                        email = params.email,
                        otpResendAvailableAt = SystemClock.elapsedRealtime() + cooldownSeconds * 1_000L,
                        registerState = UiRequestState.Success
                    )
                }
            }
            catch (e: CancellationException) {
                _uiState.update { it.copy(registerState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                Log.d("VM", "exception = ${e::class.simpleName}")

                _uiState.update {
                    it.copy(
                        registerState = UiRequestState.Error(e)
                    )
                }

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
        val password = uiState.value.password
        val error = PasswordValidator().validate(password)
            ?: if (password.toByteArray(Charsets.UTF_8).size > MAX_PASSWORD_BYTES) {
                "Mật khẩu không được vượt quá 72 byte UTF-8"
            } else null
        _uiState.update {
            it.copy(passwordError = error)
        }
    }

    fun validateConfirmPassword(){
        val error = ConfirmPasswordValidator().validate(uiState.value.password, uiState.value.confirmPassword)
        _uiState.update {
            it.copy(confirmPasswordError = error)
        }
    }
}
