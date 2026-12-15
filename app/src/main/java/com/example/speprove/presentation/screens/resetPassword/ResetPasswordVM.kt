package com.example.speprove.presentation.screens.resetPassword

import com.example.speprove.domain.params.auth.ResetPasswordParams
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.validation.ConfirmPasswordValidator
import com.example.speprove.presentation.common.ErrorMessageProvider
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
    fun resetPassword(resetToken: String) {
        val state = uiState.value
        if (state.resetPasswordState == UiRequestState.Loading || state.resetPasswordState == UiRequestState.Success) return
        validateNewPassword()
        validateConfirmPassword()
        if (!uiState.value.isResetEnable) return
        _uiState.update { it.copy(resetPasswordState = UiRequestState.Loading) }
        viewModelScope.launch {

            try {
                authUseCase.resetPassword(
                    ResetPasswordParams(
                        newPassword = state.newPassword,
                        confirmPassword = state.confirmPassword,
                        resetToken = resetToken
                    )
                )

                _uiState.value = ResetPasswordUiState(resetPasswordState = UiRequestState.Success)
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
        _uiState.update {
            it.copy(newPasswordError = ErrorMessageProvider.passwordError(it.newPassword))
        }
    }

    fun validateConfirmPassword(){
        val error = ConfirmPasswordValidator().validate(uiState.value.newPassword, uiState.value.confirmPassword)
        _uiState.update {
            it.copy(confirmPasswordError = error)
        }
    }

}
