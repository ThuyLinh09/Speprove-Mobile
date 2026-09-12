package com.example.speprove.presentation.screens.forgotPassword

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.api.auth.ForgotPasswordRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.auth.ForgotPasswordUseCase
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.presentation.common.UiRequestState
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
        if(uiState.value.emailError != null){
            validateEmail()
        }
    }

    fun send(){
        if(uiState.value.forgotPasswordState == UiRequestState.Loading){
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    forgotPasswordState = UiRequestState.Loading
                )
            }
            try {
                forgotPasswordUseCase(
                    ForgotPasswordRequest(email = uiState.value.email)
                )
                _uiState.update {
                    it.copy(
                        forgotPasswordState = UiRequestState.Success
                    )
                }
            } catch (e: AppException){
                _uiState.update {
                    it.copy(
                        forgotPasswordState = UiRequestState.Error(e)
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
}