package com.example.speprove.presentation.screens.login

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.params.auth.LoginParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.presentation.common.EmailRetryCountdown
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class LoginVM @Inject constructor(
    private val authUseCase: AuthUseCase,
    savedStateHandle: SavedStateHandle
): ViewModel(){
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()
    private val retry = EmailRetryCountdown(savedStateHandle, EmailRetryCountdown.Action.LOGIN, viewModelScope) { seconds ->
        _uiState.update { it.copy(retrySeconds = seconds) }
    }

    fun resetForm(email: String = uiState.value.email) {
        _uiState.value = LoginUiState(email = email, retrySeconds = retry.watch(EmailValidator.normalize(email)))
    }

    fun onEmailChange(email: String){
        val remaining = retry.watch(EmailValidator.normalize(email))
        _uiState.update {
            it.copy(
                email = email,
                retrySeconds = remaining,
                loginState = if (it.loginState is UiRequestState.Error) UiRequestState.Idle else it.loginState
            )
        }
        if(uiState.value.emailError != null){
            validateEmail()
        }
    }

    fun onPasswordChange(password: String){
        _uiState.update {
            it.copy(
                password = password,
                loginState = if (it.loginState is UiRequestState.Error) UiRequestState.Idle else it.loginState
            )
        }
        if(uiState.value.passwordError != null){
            validatePassword()
        }
    }

    fun login() {
        validateEmail()
        validatePassword()
        val state = uiState.value
        if (!state.isLoginEnable) return

        val params = LoginParams(email = state.normalizedEmail, password = state.password)
        submitLogin(params.email) { authUseCase.login(params) }
    }

    fun loginWithGoogle(idToken: String) {
        submitLogin { authUseCase.loginWithGoogle(GoogleLoginParams(idToken)) }
    }

    private fun submitLogin(email: String? = null, action: suspend () -> Unit) {
        val state = uiState.value.loginState
        if (state == UiRequestState.Loading || state == UiRequestState.Success) return
        _uiState.update { it.copy(loginState = UiRequestState.Loading) }
        viewModelScope.launch {
            try {
                action()
                _uiState.update { it.copy(loginState = UiRequestState.Success) }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(loginState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                val seconds = (e as? AppException.TooManyRequests)?.retryAfterSeconds ?: 0
                if (email != null && seconds > 0) {
                    retry.saveDeadline(email, seconds)
                    val remaining = retry.watch(uiState.value.normalizedEmail)
                    _uiState.update { it.copy(loginState = UiRequestState.Idle, retrySeconds = remaining) }
                } else {
                    _uiState.update { it.copy(loginState = UiRequestState.Error(e)) }
                }
            } catch (e: Exception) {
                Log.e("LoginVM", "Unexpected login failure", e)
                _uiState.update { it.copy(loginState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
    }

    fun googleSignInFailed() {
        _uiState.update {
            if (it.loginState == UiRequestState.Loading || it.loginState == UiRequestState.Success) it
            else it.copy(loginState = UiRequestState.Error(AppException.ExternalService))
        }
    }

    fun validateEmail() {
        _uiState.update { state ->
            state.copy(emailError = ErrorMessageProvider.emailError(state.normalizedEmail))
        }
    }

    fun validatePassword() {
        _uiState.update { state ->
            state.copy(passwordError = ErrorMessageProvider.passwordError(state.password))
        }
    }
}
