package com.example.speprove.presentation.screens.account

import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.domain.params.auth.SetPasswordParams
import com.example.speprove.domain.params.auth.ChangePasswordParams
import android.content.Context
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.exception.AppException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.speprove.presentation.common.pagination.PageResult
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import com.example.speprove.presentation.common.ErrorMessageProvider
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
        loadVoices()
    }

    fun updateProfile(displayName: String, avatarUri: Uri?) {
        val trimmed = displayName.trim()
        if (trimmed.isBlank() || _uiState.value.requestState == UiRequestState.Loading) return
        _uiState.update { it.copy(requestState = UiRequestState.Loading) }
        viewModelScope.launch {
            var avatarFile: File? = null
            try {
                val account = withContext(Dispatchers.IO) {
                    if (avatarUri != null) {
                        val resolver = context.contentResolver
                        val mimeType = resolver.getType(avatarUri)
                        require(mimeType?.startsWith("image/") == true) { context.getString(R.string.profile_invalid_image) }
                        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                            ?: throw IllegalArgumentException(context.getString(R.string.profile_unsupported_image_format))
                        avatarFile = File.createTempFile("profile-avatar-", ".$extension", context.cacheDir)
                        val input = resolver.openInputStream(avatarUri)
                            ?: throw IllegalArgumentException(context.getString(R.string.profile_image_read_error))
                        input.use { source -> avatarFile!!.outputStream().use { source.copyTo(it) } }
                        require(avatarFile!!.length() > 0) { context.getString(R.string.profile_empty_image) }
                    }
                    accountUseCase.updateProfile(trimmed, avatarFile)
                }
                _uiState.update {
                    it.copy(
                        account = account,
                        requestState = UiRequestState.Success,
                        snackbarMessage = context.getString(R.string.profile_update_success)
                    )
                }
                if(account.selectedVoiceId!= null && account.selectedVoiceId != _uiState.value.selectedVoiceId){
                    tokenStorage.saveSelectedVoiceId(account.selectedVoiceId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                _uiState.update { it.copy(requestState = UiRequestState.Error(e)) }
            } finally {
                avatarFile?.delete()
            }
        }
    }

    fun changePassword(currentPassword: String?, newPassword: String, confirmPassword: String){
        if (_uiState.value.requestState == UiRequestState.Loading) return
        _uiState.update { it.copy(requestState = UiRequestState.Loading) }
        viewModelScope.launch {
            try {
                if(currentPassword != null){
                    authUseCase.changePassword(
                        ChangePasswordParams(
                            currentPassword = currentPassword,
                            newPassword = newPassword,
                            confirmPassword = confirmPassword,
                        )
                    )
                }else{
                    authUseCase.setPassword(
                        SetPasswordParams(
                            newPassword = newPassword,
                            confirmPassword = confirmPassword,
                        )
                    )
                }


                _uiState.update {
                    it.copy(
                        requestState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(requestState = UiRequestState.Idle) }
                throw e
            } catch (e: AppException){
                _uiState.update {
                    it.copy(
                        requestState = UiRequestState.Error(e)
                    )
                }
            } catch (e: Exception) {
                Log.e("AccountVM", "Password change failed", e)
                _uiState.update { it.copy(requestState = UiRequestState.Error(AppException.Unknow)) }
            }
        }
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
    fun loadVoices() {
        if (_uiState.value.voiceState == UiRequestState.Loading) return

        viewModelScope.launch {
            _uiState.update { it.copy(voiceState = UiRequestState.Loading) }
            try {
                val voices = voiceUseCase.getListVoice()
                val savedId = _uiState.value.account?.selectedVoiceId
                val defaultId = when {
                    savedId != null && voices.any { it.id == savedId } -> savedId
                    else -> voices.firstOrNull { it.isDefault }?.id
                        ?: voices.firstOrNull()?.id
                        ?: ""
                }
                _uiState.update {
                    it.copy(
                        voices = voices,
                        selectedVoiceId = defaultId,
                        voiceState = UiRequestState.Success
                    )
                }
            } catch (e: AppException) {
                _uiState.update {
                    it.copy(
                        voiceState = UiRequestState.Error(
                            e
                        )
                    )
                }
            }
        }
    }

    fun selectVoice(voiceId: String) {
        if (_uiState.value.voices.none { it.id == voiceId }) return
        viewModelScope.launch {
            _uiState.update { it.copy(requestState = UiRequestState.Loading) }
            try {
                voiceUseCase.updateSelectedVoice(UpdateSelectedVoiceParams(selectedVoiceId = voiceId))
                _uiState.update {
                    it.copy(
                        selectedVoiceId = voiceId,
                        snackbarMessage = context.getString(R.string.update_voice_success),
                        requestState = UiRequestState.Success
                    )
                }
                tokenStorage.saveSelectedVoiceId(voiceId)
            } catch (e: AppException) {
                _uiState.update { it.copy(requestState = UiRequestState.Error(e)) }
            }
        }
    }

    fun logout() {
        if (_uiState.value.logoutState == UiRequestState.Loading) return
        _uiState.update { it.copy(logoutState = UiRequestState.Loading, snackbarMessage = null) }
        viewModelScope.launch {
            try {
                authUseCase.logout()
                _uiState.update { it.copy(logoutState = UiRequestState.Success) }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(logoutState = UiRequestState.Idle) }
                throw e
            } catch (e: Exception) {
                val error = e as? AppException ?: AppException.Unknow
                if (e !is AppException) Log.e("AccountVM", "Logout failed", e)
                _uiState.update {
                    it.copy(
                        logoutState = UiRequestState.Error(error),
                        snackbarMessage = context.getString(ErrorMessageProvider.get(error))
                    )
                }
            }
        }
    }


    fun dismissSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
