package com.example.speprove.presentation.screens.login

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.remote.dto.auth.LoginRequest
import com.example.speprove.data.remote.dto.auth.GoogleLoginRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.domain.validation.PasswordValidator
import com.example.speprove.presentation.common.UiRequestState
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class LoginVM @Inject constructor(
    private val authUseCase: AuthUseCase
): ViewModel(){
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(email: String){
        _uiState.update {
            it.copy(
                email = email,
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
        val request = LoginRequest(email = uiState.value.email, password = uiState.value.password)
        submitLogin { authUseCase.login(request) }
    }

    fun loginWithGoogle(idToken: String) {
        submitLogin { authUseCase.loginWithGoogle(GoogleLoginRequest(idToken)) }
    }

    private fun submitLogin(action: suspend () -> Unit) {
        if (uiState.value.loginState == UiRequestState.Loading) return
        _uiState.update { it.copy(loginState = UiRequestState.Loading) }
        viewModelScope.launch {
            try {
                action()
                _uiState.update { it.copy(loginState = UiRequestState.Success) }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(loginState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                _uiState.update { it.copy(loginState = UiRequestState.Error(e)) }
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

    fun googleSignInCancelled() {
        _uiState.update {
            if (it.loginState is UiRequestState.Error) it.copy(loginState = UiRequestState.Idle) else it
        }
    }

    fun validateEmail(){
        val error = EmailValidator().validate(uiState.value.email)
        _uiState.update {
            it.copy(emailError = error)
        }
    }
    fun validatePassword(){
        val error = PasswordValidator().validate(uiState.value.password)
        _uiState.update {
            it.copy(passwordError = error)
        }
    }
}
