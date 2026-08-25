package com.example.speprove.presentation.screens.resetPassword

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.api.auth.ResetPasswordRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.auth.ResetPasswordUseCase
import com.example.speprove.domain.validation.ConfirmPasswordValidator
import com.example.speprove.domain.validation.PasswordValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ResetPasswordVM @Inject constructor(
    private val resetPasswordUseCase: ResetPasswordUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(ResetPasswordUiState())
    val uiState : StateFlow<ResetPasswordUiState> = _uiState.asStateFlow()

    fun onNewPasswordChange(newPassword: String){
        _uiState.update {
            it.copy(newPassword = newPassword)
        }
    }

    fun onConfirmPasswordChange(confirmPassword: String){
        _uiState.update {
            it.copy(confirmPassword = confirmPassword)
        }
    }
    fun setResetToken(resetToken: String){
        _uiState.update {
            it.copy(resetToken = resetToken)
        }
    }
    fun resetPassword(){
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null
                )
            }

            try {
                resetPasswordUseCase(
                    ResetPasswordRequest(
                        newPassword = uiState.value.newPassword,
                        confirmPassword = uiState.value.confirmPassword,
                        resetToken = uiState.value.resetToken
                    )
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isResetSuccess = true
                    )
                }
            } catch (e: AppException){
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e
                    )
                }
            }
        }
    }

    fun validateNewPassword(){
        val error = PasswordValidator().validate(uiState.value.newPassword)
        _uiState.update {
            it.copy(newPasswordError = error)
        }
    }

    fun validateConfirmPassword(){
        val error = ConfirmPasswordValidator().validate(uiState.value.newPassword, uiState.value.confirmPassword)
        _uiState.update {
            it.copy(confirmPasswordError = error)
        }
    }

}