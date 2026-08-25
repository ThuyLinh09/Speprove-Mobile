package com.example.speprove.presentation.screens.forgotPassword

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.api.auth.ForgotPasswordRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.auth.ForgotPasswordUseCase
import com.example.speprove.domain.validation.EmailValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForgotPasswordVM @Inject constructor(
    private val forgotPasswordUseCase: ForgotPasswordUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onEmailChange(email: String){
        _uiState.update {
            it.copy(email = email)
        }
    }

    fun send(){
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null
                )
            }
            try {
                forgotPasswordUseCase(
                    ForgotPasswordRequest(email = uiState.value.email)
                )
                _uiState.update {
                    it.copy(isLoading = false, isSendSuccess = true)
                }
            } catch (e: AppException){
                _uiState.update {
                    it.copy(isLoading = false, error = e)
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
}