package com.example.speprove.presentation.screens.register

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.api.auth.RegisterRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.auth.RegisterUseCase
import com.example.speprove.domain.validation.ConfirmPasswordValidator
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.domain.validation.PasswordValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RegisterVM @Inject constructor(
    private val registerUseCase: RegisterUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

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
    fun onConfirmPasswordChange(confirmPassword: String){
        _uiState.update {
            it.copy(confirmPassword = confirmPassword)
        }
    }
    fun register(){
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null
                )
            }

            try {
                registerUseCase(
                    RegisterRequest(
                        email = uiState.value.email,
                        password = uiState.value.password,
                        confirmPassword = uiState.value.confirmPassword
                    )
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRegisterSuccess = true
                    )
                }
            }
            catch (e: AppException){
                Log.d("VM", "exception = ${e::class.simpleName}")

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e
                    )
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

    fun validateConfirmPassword(){
        val error = ConfirmPasswordValidator().validate(uiState.value.password, uiState.value.confirmPassword)
        _uiState.update {
            it.copy(confirmPasswordError = error)
        }
    }
}