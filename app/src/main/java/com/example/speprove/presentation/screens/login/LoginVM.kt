package com.example.speprove.presentation.screens.login

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.params.auth.LoginParams
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val emailPattern = Regex("""\S+@\S+\.\S+""")

@HiltViewModel
class LoginVM @Inject constructor(
    private val authUseCase: AuthUseCase
): ViewModel(){
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onPasswordReset() {
        _uiState.update { LoginUiState(email = it.email) }
    }

    fun onEmailChange(email: String){
        _uiState.update {
            it.copy(
                email = email,
                retrySeconds = 0,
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
                loginState = if (it.retrySeconds == 0 && it.loginState is UiRequestState.Error) {
                    UiRequestState.Idle
                } else it.loginState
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
        submitLogin(showRetryTime = true) { authUseCase.login(params) }
    }

    fun loginWithGoogle(idToken: String) {
        submitLogin { authUseCase.loginWithGoogle(GoogleLoginParams(idToken)) }
    }

    private fun submitLogin(showRetryTime: Boolean = false, action: suspend () -> Unit) {
        if (uiState.value.loginState == UiRequestState.Loading) return
        _uiState.update { it.copy(loginState = UiRequestState.Loading, retrySeconds = 0) }
        viewModelScope.launch {
            try {
                action()
                _uiState.update { it.copy(loginState = UiRequestState.Success) }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(loginState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                val seconds = (e as? AppException.TooManyRequests)?.retryAfterSeconds
                if (showRetryTime && seconds != null && seconds > 0) {
                    showRetryCountdown(e, seconds)
                } else {
                    _uiState.update { it.copy(loginState = UiRequestState.Error(e)) }
                }
            } catch (e: Exception) {
                Log.e("LoginVM", "Unexpected login failure", e)
                _uiState.update { it.copy(loginState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
    }

    private suspend fun showRetryCountdown(error: AppException, seconds: Int) {
        val failure = UiRequestState.Error(error)
        val deadline = SystemClock.elapsedRealtime() + seconds * 1_000L
        _uiState.update { it.copy(loginState = failure, retrySeconds = seconds) }
        while (uiState.value.loginState === failure) {
            delay(1_000L)
            val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            _uiState.update {
                if (it.loginState !== failure) it
                else if (remaining == 0L) it.copy(loginState = UiRequestState.Idle, retrySeconds = 0)
                else it.copy(retrySeconds = ((remaining + 999) / 1_000).toInt())
            }
        }
    }

    fun googleSignInFailed() {
        _uiState.update {
            if (it.loginState == UiRequestState.Loading || it.loginState == UiRequestState.Success) it
            else it.copy(loginState = UiRequestState.Error(AppException.ExternalService), retrySeconds = 0)
        }
    }

    fun googleSignInCancelled() {
        _uiState.update {
            if (it.retrySeconds == 0 && it.loginState is UiRequestState.Error) it.copy(loginState = UiRequestState.Idle) else it
        }
    }

    fun validateEmail() {
        _uiState.update { state ->
            val email = state.normalizedEmail
            val error = when {
                email.isEmpty() -> R.string.login_email_required
                !emailPattern.matches(email) -> R.string.login_email_invalid
                else -> null
            }
            state.copy(emailError = error)
        }
    }

    fun validatePassword() {
        _uiState.update { state ->
            state.copy(passwordError = ErrorMessageProvider.passwordError(state.password))
        }
    }
}
