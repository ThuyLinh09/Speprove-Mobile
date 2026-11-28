package com.example.speprove.presentation.screens.verify

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.remote.dto.auth.VerifyRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AuthUseCase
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
class VerifyForgotPasswordVM @Inject constructor(
    private val authUseCase: AuthUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow(VerifyUiState())
    val uiState: StateFlow<VerifyUiState> = _uiState.asStateFlow()

    fun onOtpChange(otp: String){
        _uiState.update {
            it.copy(otpText = otp)
        }
    }

    fun verify(){
        if (_uiState.value.verifyState == UiRequestState.Loading) return
        _uiState.update { it.copy(verifyState = UiRequestState.Loading) }
        viewModelScope.launch {

            try {
                val response = authUseCase.verifyForgotPassword(
                    VerifyRequest(
                        email = uiState.value.email,
                        otp = uiState.value.otpText
                    )
                )

                _uiState.update {
                    it.copy(
                        resetToken = response.resetToken,
                        verifyState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(verifyState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException) {
                _uiState.update {
                    it.copy(
                        verifyState = UiRequestState.Error(e)
                    )
                }
            } catch (e: Exception) {
                Log.e("VerifyForgotPasswordVM", "Authentication request failed", e)
                _uiState.update { it.copy(verifyState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
    }

    fun setEmail(email: String){
        _uiState.update {
            it.copy(email = email)
        }
    }
}