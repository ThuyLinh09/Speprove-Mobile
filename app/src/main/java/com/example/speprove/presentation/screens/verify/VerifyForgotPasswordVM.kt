package com.example.speprove.presentation.screens.verify

import com.example.speprove.domain.params.auth.VerifyParams
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

    var resetToken: String? = null
        private set

    fun clearResetToken() {
        resetToken = null
    }

    override fun onCleared() {
        clearResetToken()
        super.onCleared()
    }

    fun onOtpChange(otp: String){
        _uiState.update {
            it.copy(otpText = otp)
        }
    }

    fun verify(){
        val state = uiState.value
        if (!state.canVerify) return
        _uiState.update { it.copy(verifyState = UiRequestState.Loading) }
        viewModelScope.launch {

            try {
                resetToken = authUseCase.verifyForgotPassword(
                    VerifyParams(
                        email = state.email,
                        otp = state.otpText
                    )
                )

                _uiState.update {
                    it.copy(
                        otpText = "",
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
