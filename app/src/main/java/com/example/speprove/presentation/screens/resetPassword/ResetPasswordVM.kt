package com.example.speprove.presentation.screens.resetPassword

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.remote.dto.auth.ResetPasswordRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.validation.ConfirmPasswordValidator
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
class ResetPasswordVM @Inject constructor(
    private val authUseCase: AuthUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(ResetPasswordUiState())
    val uiState : StateFlow<ResetPasswordUiState> = _uiState.asStateFlow()

    fun onNewPasswordChange(newPassword: String){
        _uiState.update {
            it.copy(newPassword = newPassword)
        }
        if(uiState.value.newPasswordError != null){
            validateNewPassword()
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
    fun setResetToken(resetToken: String){
        _uiState.update {
            it.copy(resetToken = resetToken)
        }
    }
    fun resetPassword(){
        if (_uiState.value.resetPasswordState == UiRequestState.Loading) return
        _uiState.update { it.copy(resetPasswordState = UiRequestState.Loading) }
        viewModelScope.launch {

            try {
                authUseCase.resetPassword(
                    ResetPasswordRequest(
                        newPassword = uiState.value.newPassword,
                        confirmPassword = uiState.value.confirmPassword,
                        resetToken = uiState.value.resetToken
                    )
                )

                _uiState.update {
                    it.copy(
                        resetPasswordState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(resetPasswordState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                _uiState.update {
                    it.copy(
                        resetPasswordState = UiRequestState.Error(e)
                    )
                }
            } catch (e: Exception) {
                Log.e("ResetPasswordVM", "Authentication request failed", e)
                _uiState.update { it.copy(resetPasswordState = UiRequestState.Error(AppException.Unknow)) }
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