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
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.countDownRetry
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
    private val retrySecondsByEmail = mutableMapOf<String, Int>()

    private fun RegisterUiState.clearRequestError(): RegisterUiState =
        if (registerState is UiRequestState.Error) {
            copy(registerState = UiRequestState.Idle)
        } else this

    fun onFullNameChange(fullName: String) {
        _uiState.update { it.copy(fullName = fullName).clearRequestError() }
        if (uiState.value.fullNameError != null) {
            validateFullName()
        }
    }

    fun onEmailChange(email: String) {
        val remaining = retrySecondsByEmail[EmailValidator.normalize(email)] ?: 0
        _uiState.update { state ->
            state.copy(email = email, retrySeconds = remaining).clearRequestError()
        }
        if(uiState.value.emailError != null){
            validateEmail()
        }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password).clearRequestError() }
        if(uiState.value.passwordError != null){
            validatePassword()
        }
        if (uiState.value.confirmPassword.isNotEmpty()) {
            validateConfirmPassword()
        }
    }

    fun onConfirmPasswordChange(confirmPassword: String) {
        val state = uiState.value
        _uiState.update { it.copy(confirmPassword = confirmPassword).clearRequestError() }
        if (state.confirmPasswordError != null ||
            (state.confirmPassword.isNotEmpty() && state.confirmPassword == state.password)
        ) {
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
            email = state.normalizedEmail,
            fullName = state.fullName.trim(),
            password = state.password,
            confirmPassword = state.confirmPassword
        )
        submitRegistration(params.email) {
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

    private fun submitRegistration(email: String? = null, action: suspend () -> RegisterUiState) {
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
                val seconds = (e as? AppException.TooManyRequests)?.retryAfterSeconds ?: 0
                if (email != null && seconds > 0) {
                    retrySecondsByEmail[email] = seconds
                    _uiState.update {
                        it.copy(
                            registerState = UiRequestState.Idle,
                            retrySeconds = retrySecondsByEmail[it.normalizedEmail] ?: 0
                        )
                    }
                    countDownRetry(seconds) { remaining -> updateRetryTime(email, remaining) }
                } else {
                    _uiState.update { it.copy(registerState = UiRequestState.Error(e)) }
                }
            } catch (e: Exception) {
                Log.e("RegisterVM", "Authentication request failed", e)
                _uiState.update { it.copy(registerState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
    }

    private fun updateRetryTime(email: String, remaining: Int) {
        if (remaining == 0) retrySecondsByEmail.remove(email)
        else retrySecondsByEmail[email] = remaining
        _uiState.update {
            if (it.normalizedEmail == email) it.copy(retrySeconds = remaining) else it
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

    fun validateEmail() {
        _uiState.update {
            it.copy(emailError = ErrorMessageProvider.emailError(it.normalizedEmail))
        }
    }

    fun validatePassword(){
        _uiState.update {
            it.copy(passwordError = ErrorMessageProvider.passwordError(it.password))
        }
    }

    fun validateConfirmPassword() {
        _uiState.update {
            it.copy(confirmPasswordError = ErrorMessageProvider.confirmPasswordError(it.password, it.confirmPassword))
        }
    }
}
