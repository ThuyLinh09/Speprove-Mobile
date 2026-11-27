package com.example.speprove.presentation.screens.login

import androidx.lifecycle.ViewModel;
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.api.auth.LoginRequest
import com.example.speprove.domain.api.auth.GoogleLoginRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.domain.validation.PasswordValidator
import com.example.speprove.presentation.common.UiRequestState
import javax.inject.Inject;
import dagger.hilt.android.lifecycle.HiltViewModel;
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
                loginState = UiRequestState.Idle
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
                loginState = UiRequestState.Idle
            )
        }
        if(uiState.value.passwordError != null){
            validatePassword()
        }
    }

    fun login(){
        if(uiState.value.loginState == UiRequestState.Loading){
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    loginState = UiRequestState.Loading
                )
            }

            try {
                authUseCase.login(
                    LoginRequest(
                        email =  uiState.value.email,
                        password = uiState.value.password
                    )
                )

                _uiState.update {
                    it.copy(
                        loginState = UiRequestState.Success
                    )
                }
            }
            catch (e: AppException) {

                _uiState.update {
                    it.copy(
                        loginState = UiRequestState.Error(e)
                    )
                }

            }
        }
    }

    fun loginWithGoogle(idToken: String) {
        if (uiState.value.loginState == UiRequestState.Loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(loginState = UiRequestState.Loading) }
            try {
                authUseCase.loginWithGoogle(GoogleLoginRequest(idToken))
                _uiState.update { it.copy(loginState = UiRequestState.Success) }
            } catch (e: Exception) {
                val appException = (e as? AppException) ?: AppException.Unknow
                _uiState.update { it.copy(loginState = UiRequestState.Error(appException)) }
            }
        }
    }

    fun googleSignInFailed() {
        _uiState.update { it.copy(loginState = UiRequestState.Error(AppException.ExternalService)) }
    }

    fun googleSignInCancelled() {
        _uiState.update { it.copy(loginState = UiRequestState.Idle) }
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