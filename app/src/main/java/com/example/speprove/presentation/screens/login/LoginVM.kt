package com.example.speprove.presentation.screens.login

import androidx.lifecycle.ViewModel;
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.api.auth.LoginRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.auth.LoginUseCase
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.domain.validation.PasswordValidator
import javax.inject.Inject;
import dagger.hilt.android.lifecycle.HiltViewModel;
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class LoginVM @Inject constructor(
    private val loginUseCase: LoginUseCase
): ViewModel(){
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(email: String){
        _uiState.update {
            it.copy(email = email)
        }
    }

    fun onPasswordChange(password: String){
        _uiState.update {
            it.copy(password = password)
        }
    }

    fun login(){
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null
                )
            }

            try {
                loginUseCase(
                    LoginRequest(
                        email =  uiState.value.email,
                        password = uiState.value.password
                    )
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoginSuccess = true
                    )
                }
            }
            catch (e: AppException) {

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e                   )
                }

            }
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