package com.example.speprove.presentation.screens.account

import android.content.Context
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.compose.ui.res.stringResource
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.ErrorMessageProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.domain.api.auth.ChangePasswordRequest
import com.example.speprove.domain.api.auth.RegisterRequest
import com.example.speprove.domain.api.auth.ResetPasswordRequest
import com.example.speprove.domain.api.auth.SetPasswordRequest
import com.example.speprove.domain.api.voice.UpdateSelectedVoiceRequest
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AccountVM @Inject constructor(
    private val tokenStorage: TokenStorage,
    private val voiceUseCase: VoiceUseCase,
    private val accountUseCase: AccountUseCase,
    private val authUseCase: AuthUseCase,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AccountUiState(
            selectedVoiceId = tokenStorage.getSelectedVoiceId().orEmpty()
        )
    )
    val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()


    init {
        loadProfile()

    }



    fun loadProfile() {
        if (_uiState.value.accountState == UiRequestState.Loading) return

        viewModelScope.launch {
            _uiState.update { it.copy(accountState = UiRequestState.Loading) }
            try {
                val account = accountUseCase.getProfile()
                _uiState.update {
                    it.copy(
                        account = account,
                        accountState = UiRequestState.Success
                    )
                }
            } catch (e: AppException) {
                _uiState.update {
                    it.copy(
                        accountState = UiRequestState.Error(
                            e
                        )
                    )
                }
            }
        }
    }






    fun logout() {

        viewModelScope.launch {

            try {
                authUseCase.logout()
                tokenStorage.clear()
            }
            catch (e: AppException){
                Log.d("VM", "exception = ${e::class.simpleName}")

            }
        }
    }


    fun dismissSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
