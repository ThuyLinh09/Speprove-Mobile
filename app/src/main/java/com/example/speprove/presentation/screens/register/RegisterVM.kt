package com.example.speprove.presentation.screens.register

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.remote.dto.auth.RegisterRequest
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

@HiltViewModel
class RegisterVM @Inject constructor(
    private val authUseCase: AuthUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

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
    }
    fun onConfirmPasswordChange(confirmPassword: String){
        _uiState.update {
            it.copy(confirmPassword = confirmPassword)
        }
        if(uiState.value.confirmPasswordError != null){
            validateConfirmPassword()
        }
    }
    fun register(){
        if (_uiState.value.registerState == UiRequestState.Loading) return
        _uiState.update { it.copy(registerState = UiRequestState.Loading) }
        viewModelScope.launch {

            try {
                authUseCase.register(
                    RegisterRequest(
                        email = uiState.value.email,
                        password = uiState.value.password,
                        confirmPassword = uiState.value.confirmPassword
                    )
                )

                _uiState.update {
                    it.copy(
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