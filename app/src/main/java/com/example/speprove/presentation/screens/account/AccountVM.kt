package com.example.speprove.presentation.screens.account

import android.content.Context
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.ChangePasswordParams
import com.example.speprove.domain.params.auth.SetPasswordParams
import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class AccountVM @Inject constructor(
    private val tokenStorage: TokenStorage,
    private val voiceUseCase: VoiceUseCase,
    private val accountUseCase: AccountUseCase,
    private val authUseCase: AuthUseCase,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        AccountUiState(selectedVoiceId = tokenStorage.getSelectedVoiceId().orEmpty())
    )
    val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()
    private var profileJob: Job? = null

    init {
        loadProfile()
        loadVoices()
    }

    fun updateProfile(displayName: String, avatarUri: Uri?) {
        val trimmed = displayName.trim()
        if (trimmed.isBlank() || _uiState.value.account == null || hasPendingAccountChange()) return
        cancelProfileLoad()
        _uiState.update {
            it.copy(profileUpdateState = UiRequestState.Loading, profileImageError = null, snackbarMessage = null)
        }
        viewModelScope.launch {
            var avatarFile: File? = null
            try {
                if (avatarUri != null) {
                    withContext(Dispatchers.IO) {
                        try {
                            val resolver = context.contentResolver
                            val mimeType = resolver.getType(avatarUri)
                            if (mimeType?.startsWith("image/") != true) {
                                throw ProfileImageException(R.string.profile_invalid_image)
                            }
                            val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                                ?: throw ProfileImageException(R.string.profile_unsupported_image_format)
                            val file = File.createTempFile("profile-avatar-", ".$extension", context.cacheDir)
                            avatarFile = file
                            val input = resolver.openInputStream(avatarUri)
                                ?: throw ProfileImageException(R.string.profile_image_read_error)
                            input.use { source -> file.outputStream().use { source.copyTo(it) } }
                            ensureActive()
                            if (file.length() == 0L) throw ProfileImageException(R.string.profile_empty_image)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: ProfileImageException) {
                            throw e
                        } catch (e: Exception) {
                            ensureActive()
                            Log.e("AccountVM", "Failed to read profile image", e)
                            throw ProfileImageException(R.string.profile_image_read_error)
                        }
                    }
                }
                val account = accountUseCase.updateProfile(trimmed, avatarFile)
                ensureActive()
                _uiState.update {
                    val updated = it.copy(
                        account = account,
                        accountState = UiRequestState.Success,
                        profileUpdateState = UiRequestState.Success,
                        snackbarMessage = context.getString(R.string.profile_update_success)
                    )
                    updated.copy(selectedVoiceId = resolveSelectedVoiceId(updated))
                }
                account.selectedVoiceId?.let(tokenStorage::saveSelectedVoiceId)
            } catch (e: CancellationException) {
                _uiState.update { it.copy(profileUpdateState = UiRequestState.Idle) }
                throw e
            } catch (e: ProfileImageException) {
                ensureActive()
                _uiState.update {
                    it.copy(
                        profileUpdateState = UiRequestState.Error(AppException.Validation),
                        profileImageError = e.messageRes
                    )
                }
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Profile update failed")
                _uiState.update { it.copy(profileUpdateState = UiRequestState.Error(error)) }
            } finally {
                avatarFile?.delete()
            }
        }
    }

    fun changePassword(currentPassword: String?, newPassword: String, confirmPassword: String) {
        if (_uiState.value.account == null || hasPendingAccountChange()) return
        cancelProfileLoad()
        _uiState.update { it.copy(passwordState = UiRequestState.Loading, snackbarMessage = null) }
        viewModelScope.launch {
            try {
                if (currentPassword != null) {
                    authUseCase.changePassword(
                        ChangePasswordParams(
                            currentPassword = currentPassword,
                            newPassword = newPassword,
                            confirmPassword = confirmPassword
                        )
                    )
                } else {
                    authUseCase.setPassword(
                        SetPasswordParams(newPassword = newPassword, confirmPassword = confirmPassword)
                    )
                }
                ensureActive()
                _uiState.update {
                    it.copy(
                        account = it.account?.copy(hasPassword = true),
                        passwordState = UiRequestState.Success,
                        snackbarMessage = context.getString(R.string.password_changed_success)
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(passwordState = UiRequestState.Idle) }
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Password change failed")
                _uiState.update { it.copy(passwordState = UiRequestState.Error(error)) }
            }
        }
    }

    fun loadProfile() {
        if (_uiState.value.accountState == UiRequestState.Loading || hasPendingAccountChange()) return
        _uiState.update { it.copy(accountState = UiRequestState.Loading) }
        profileJob = viewModelScope.launch {
            try {
                val account = accountUseCase.getProfile()
                ensureActive()
                _uiState.update {
                    val updated = it.copy(account = account, accountState = UiRequestState.Success)
                    updated.copy(selectedVoiceId = resolveSelectedVoiceId(updated))
                }
                account.selectedVoiceId?.let(tokenStorage::saveSelectedVoiceId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Failed to load profile")
                _uiState.update { it.copy(accountState = UiRequestState.Error(error)) }
            }
        }
    }

    fun loadVoices() {
        if (_uiState.value.voiceState == UiRequestState.Loading ||
            _uiState.value.logoutState == UiRequestState.Loading || _uiState.value.logoutState == UiRequestState.Success
        ) return
        _uiState.update { it.copy(voiceState = UiRequestState.Loading) }
        viewModelScope.launch {
            try {
                val voices = voiceUseCase.getListVoice()
                ensureActive()
                _uiState.update {
                    val updated = it.copy(voices = voices, voiceState = UiRequestState.Success)
                    updated.copy(selectedVoiceId = resolveSelectedVoiceId(updated))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Failed to load voices")
                _uiState.update { it.copy(voiceState = UiRequestState.Error(error)) }
            }
        }
    }

    fun selectVoice(voiceId: String) {
        val state = _uiState.value
        if (state.account == null || hasPendingAccountChange() || state.voiceState != UiRequestState.Success ||
            state.voices.none { it.id == voiceId }
        ) return
        if (voiceId == state.account.selectedVoiceId) {
            _uiState.update { it.copy(voiceUpdateState = UiRequestState.Success) }
            return
        }
        cancelProfileLoad()
        _uiState.update { it.copy(voiceUpdateState = UiRequestState.Loading, snackbarMessage = null) }
        viewModelScope.launch {
            try {
                voiceUseCase.updateSelectedVoice(UpdateSelectedVoiceParams(selectedVoiceId = voiceId))
                ensureActive()
                tokenStorage.saveSelectedVoiceId(voiceId)
                _uiState.update {
                    it.copy(
                        account = it.account?.copy(selectedVoiceId = voiceId),
                        selectedVoiceId = voiceId,
                        voiceUpdateState = UiRequestState.Success,
                        snackbarMessage = context.getString(R.string.update_voice_success)
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(voiceUpdateState = UiRequestState.Idle) }
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Voice selection failed")
                _uiState.update { it.copy(voiceUpdateState = UiRequestState.Error(error)) }
            }
        }
    }

    fun logout() {
        if (hasPendingAccountChange()) return
        cancelProfileLoad()
        _uiState.update { it.copy(logoutState = UiRequestState.Loading, snackbarMessage = null) }
        viewModelScope.launch {
            try {
                authUseCase.logout()
                ensureActive()
                _uiState.update { it.copy(logoutState = UiRequestState.Success) }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(logoutState = UiRequestState.Idle) }
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Logout failed")
                _uiState.update {
                    it.copy(
                        logoutState = UiRequestState.Error(error),
                        snackbarMessage = context.getString(ErrorMessageProvider.get(error))
                    )
                }
            }
        }
    }

    fun resetProfileUpdateState() {
        _uiState.update {
            if (it.profileUpdateState == UiRequestState.Loading) it
            else it.copy(profileUpdateState = UiRequestState.Idle, profileImageError = null)
        }
    }

    fun resetPasswordState() {
        _uiState.update {
            if (it.passwordState == UiRequestState.Loading) it else it.copy(passwordState = UiRequestState.Idle)
        }
    }

    fun resetVoiceUpdateState() {
        _uiState.update {
            if (it.voiceUpdateState == UiRequestState.Loading) it else it.copy(voiceUpdateState = UiRequestState.Idle)
        }
    }

    fun dismissSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun hasPendingAccountChange(): Boolean = _uiState.value.let {
        it.profileUpdateState == UiRequestState.Loading || it.passwordState == UiRequestState.Loading ||
            it.voiceUpdateState == UiRequestState.Loading || it.logoutState == UiRequestState.Loading ||
            it.logoutState == UiRequestState.Success
    }

    private fun cancelProfileLoad() {
        profileJob?.cancel()
        _uiState.update {
            if (it.accountState != UiRequestState.Loading) it
            else it.copy(accountState = if (it.account != null) UiRequestState.Success else UiRequestState.Idle)
        }
    }

    private fun resolveSelectedVoiceId(state: AccountUiState): String {
        val savedId = state.account?.selectedVoiceId?.takeIf { it.isNotBlank() }
            ?: state.selectedVoiceId
        return when {
            state.voices.isEmpty() -> savedId
            state.voices.any { it.id == savedId } -> savedId
            else -> state.voices.firstOrNull { it.isDefault }?.id ?: state.voices.first().id
        }
    }

    private fun appError(error: Exception, message: String): AppException {
        if (error is AppException) return error
        Log.e("AccountVM", message, error)
        return AppException.Unknow
    }

    private class ProfileImageException(val messageRes: Int) : Exception()
}
