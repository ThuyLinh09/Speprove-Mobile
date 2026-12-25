package com.example.speprove.presentation.screens.account

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.models.account.ProfileDetails
import com.example.speprove.domain.models.file.FilePurpose
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.models.voice.defaultVoiceId
import com.example.speprove.domain.params.auth.ChangePasswordParams
import com.example.speprove.domain.params.auth.SetPasswordParams
import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.domain.validation.PasswordValidator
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
    private val accountGeneration = tokenStorage.accountSessionGeneration()
    private val _uiState = MutableStateFlow(AccountUiState())
    val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()
    private var profileJob: Job? = null
    private var refreshPending = false
    private var uploadedAvatar: UploadedAvatar? = null

    init {
        loadVoices()
    }

    fun updateProfile(
        displayName: String?,
        avatarUri: Uri?,
        removeAvatar: Boolean,
        details: ProfileDetails? = null
    ) {
        val trimmed = displayName?.trim()
        val accountId = _uiState.value.account?.id ?: return
        if (hasPendingAccountChange()) return
        if (trimmed == null && avatarUri == null && !removeAvatar && details == null) return
        if (details?.isValid == false) return
        if (trimmed != null && trimmed.length !in 1..MAX_DISPLAY_NAME_LENGTH) return
        cancelProfileLoad(reloadAfterChange = true)
        _uiState.update {
            it.copy(profileUpdateState = UiRequestState.Loading, profileImageError = null, snackbarMessage = null)
        }
        viewModelScope.launch {
            var avatarFile: File? = null
            try {
                val cached = uploadedAvatar?.takeIf { it.accountId == accountId && it.uri == avatarUri }
                val avatarId = if (avatarUri != null && cached == null) {
                    val image = withContext(Dispatchers.IO) {
                        try {
                            val resolver = context.contentResolver
                            val extension = FilePurpose.AVATAR.extensionFor(resolver.getType(avatarUri))
                                ?: throw ProfileImageException(R.string.profile_unsupported_image_format)
                            val file = File.createTempFile("profile-avatar-", ".$extension", context.cacheDir)
                            avatarFile = file
                            val input = resolver.openInputStream(avatarUri)
                                ?: throw ProfileImageException(R.string.profile_image_read_error)
                            input.use { source ->
                                file.outputStream().use { output ->
                                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                    var total = 0L
                                    while (true) {
                                        ensureActive()
                                        val count = source.read(buffer)
                                        if (count < 0) break
                                        total += count
                                        if (total > FilePurpose.AVATAR.maxSizeBytes) {
                                            throw ProfileImageException(R.string.profile_image_too_large)
                                        }
                                        output.write(buffer, 0, count)
                                    }
                                }
                            }
                            ensureActive()
                            if (file.length() == 0L) throw ProfileImageException(R.string.profile_empty_image)
                            file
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
                    accountUseCase.uploadAvatar(image).also { id ->
                        uploadedAvatar = UploadedAvatar(accountId, avatarUri, id)
                    }
                } else cached?.id
                val account = accountUseCase.updateProfile(trimmed, avatarId, removeAvatar, details?.normalized())
                ensureActive()
                applyProfile(account, edited = true)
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
                if (error == AppException.NotFound || error == AppException.Conflict || error == AppException.ResourceGone) {
                    uploadedAvatar = null
                }
                _uiState.update {
                    it.copy(
                        profileUpdateState = UiRequestState.Error(error),
                        profileImageError = if (error == AppException.UploadRejected) ErrorMessageProvider.get(error) else null
                    )
                }
            } finally {
                avatarFile?.delete()
                resumeProfileRefresh()
            }
        }
    }

    fun changePassword(currentPassword: String?, newPassword: String, confirmPassword: String) {
        val account = _uiState.value.account ?: return
        val generation = tokenStorage.accountSessionGeneration()
        if (hasPendingAccountChange() || account.hasPassword != (currentPassword != null) ||
            (currentPassword != null && PasswordValidator.validate(currentPassword) != null) ||
            PasswordValidator.validate(newPassword) != null || newPassword != confirmPassword
        ) return
        cancelProfileLoad(reloadAfterChange = true)
        _uiState.update { it.copy(passwordState = UiRequestState.Loading, snackbarMessage = null) }
        viewModelScope.launch {
            try {
                if (currentPassword != null) {
                    changeExistingPassword(
                        ChangePasswordParams(currentPassword, newPassword, confirmPassword),
                        generation ?: throw AppException.TokenMissing
                    )
                    ensureActive()
                    endPasswordSession(generation, UiRequestState.Success)
                    return@launch
                }
                val messageRes = setInitialPassword(
                    account.id,
                    SetPasswordParams(password = newPassword, confirmPassword = confirmPassword)
                )
                ensureActive()
                _uiState.update {
                    it.copy(
                        account = it.account?.copy(hasPassword = true),
                        passwordState = UiRequestState.Success,
                        snackbarMessage = context.getString(messageRes)
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(passwordState = UiRequestState.Idle) }
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Password change failed")
                if (error.endsSession()) {
                    endPasswordSession(generation, UiRequestState.Error(error))
                } else {
                    _uiState.update { it.copy(passwordState = UiRequestState.Error(error)) }
                }
            } finally {
                resumeProfileRefresh()
            }
        }
    }

    private suspend fun setInitialPassword(accountId: String, params: SetPasswordParams): Int {
        return try {
            authUseCase.setPassword(params)
            R.string.account_password_set
        } catch (error: AppException) {
            if (error != AppException.PasswordAlreadySet && !error.isUncertainPasswordResult()) throw error
            val refreshed = accountUseCase.getProfile()
            if (refreshed.id != accountId) throw AppException.InvalidServerResponse
            applyProfile(refreshed)
            if (!refreshed.hasPassword) throw error
            R.string.account_password_already_set
        }
    }

    private suspend fun changeExistingPassword(params: ChangePasswordParams, generation: Long) {
        checkPendingPasswordSession()
        tokenStorage.markPasswordCheckPending(generation)
        try {
            authUseCase.changePassword(params)
        } catch (error: AppException) {
            if (error.isUncertainPasswordResult()) {
                checkPendingPasswordSession()
            } else if (!error.endsSession()) {
                tokenStorage.clearPendingPasswordCheck(generation)
            }
            throw error
        }
    }

    private fun AppException.isUncertainPasswordResult() =
        this == AppException.NetworkUnavailable || this == AppException.ServiceTimeout ||
            this == AppException.InvalidServerResponse || this == AppException.InternalServer

    private suspend fun checkPendingPasswordSession() {
        if (tokenStorage.hasPendingPasswordCheck()) authUseCase.refreshSession()
    }

    private fun endPasswordSession(generation: Long?, result: UiRequestState) {
        if (!tokenStorage.clearSessionIfCurrent(generation)) {
            _uiState.update { it.copy(passwordState = UiRequestState.Idle) }
            return
        }
        _uiState.update { it.copy(passwordState = result, logoutState = UiRequestState.Success) }
    }

    fun loadProfile() {
        if (_uiState.value.accountState == UiRequestState.Loading || _uiState.value.logoutState == UiRequestState.Success) return
        if (hasPendingAccountChange()) {
            refreshPending = true
            return
        }
        _uiState.update { it.copy(accountState = UiRequestState.Loading) }
        val generation = tokenStorage.accountSessionGeneration()
        profileJob = viewModelScope.launch {
            try {
                checkPendingPasswordSession()
                val account = accountUseCase.getProfile()
                ensureActive()
                applyProfile(account)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Failed to load profile")
                if (tokenStorage.hasPendingPasswordCheck() && error.endsSession()) {
                    endPasswordSession(generation, UiRequestState.Error(error))
                    return@launch
                }
                _uiState.update { it.copy(accountState = UiRequestState.Error(error)) }
            }
        }
    }

    private fun applyProfile(account: Account, edited: Boolean = false) {
        refreshPending = false
        val state = _uiState.value
        val savedId = account.selectedVoiceId.orEmpty()
        val refreshVoices = state.voiceState == UiRequestState.Success && savedId.isNotBlank() &&
            state.account?.selectedVoiceId != savedId && state.voices.none { it.id == savedId }
        _uiState.update {
            it.copy(
                account = account,
                accountState = UiRequestState.Success,
                selectedVoiceId = if (refreshVoices || it.voiceState != UiRequestState.Success) savedId
                    else it.voices.resolveVoiceId(savedId),
                profileUpdateState = if (edited) UiRequestState.Success else it.profileUpdateState,
                snackbarMessage = if (edited) context.getString(R.string.profile_update_success) else it.snackbarMessage
            )
        }
        tokenStorage.saveSelectedVoiceId(_uiState.value.selectedVoiceId, accountGeneration)
        if (refreshVoices) loadVoices()
    }

    suspend fun getVoiceSample(voiceId: String): String = voiceUseCase.getSampleAudioUrl(voiceId)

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
                    it.copy(
                        voices = voices,
                        voiceState = UiRequestState.Success,
                        selectedVoiceId = voices.resolveVoiceId(it.account?.selectedVoiceId.orEmpty())
                    )
                }
                val state = _uiState.value
                if (state.account != null) tokenStorage.saveSelectedVoiceId(state.selectedVoiceId, accountGeneration)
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
        cancelProfileLoad(reloadAfterChange = true)
        _uiState.update { it.copy(voiceUpdateState = UiRequestState.Loading, snackbarMessage = null) }
        viewModelScope.launch {
            try {
                voiceUseCase.updateSelectedVoice(UpdateSelectedVoiceParams(selectedVoiceId = voiceId))
                ensureActive()
                tokenStorage.saveSelectedVoiceId(voiceId, accountGeneration)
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
                if (error == AppException.NotFound) loadVoices()
            } finally {
                resumeProfileRefresh()
            }
        }
    }

    fun logout() {
        if (hasPendingAccountChange()) return
        val generation = tokenStorage.accountSessionGeneration()
        if (generation != null && generation != accountGeneration) return
        cancelProfileLoad(reloadAfterChange = true)
        _uiState.update { it.copy(logoutState = UiRequestState.Loading, snackbarMessage = null) }
        viewModelScope.launch {
            try {
                authUseCase.logout()
                ensureActive()
                val loggedOut = tokenStorage.accountSessionGeneration() == null
                _uiState.update {
                    it.copy(logoutState = if (loggedOut) UiRequestState.Success else UiRequestState.Idle)
                }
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
            } finally {
                resumeProfileRefresh()
            }
        }
    }

    fun resetProfileUpdateState() {
        if (_uiState.value.profileUpdateState == UiRequestState.Loading) return
        uploadedAvatar = null
        _uiState.update {
            it.copy(profileUpdateState = UiRequestState.Idle, profileImageError = null)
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

    private fun resumeProfileRefresh() {
        if (!refreshPending) return
        refreshPending = false
        loadProfile()
    }

    fun cancelProfileLoad(reloadAfterChange: Boolean = false) {
        refreshPending = reloadAfterChange && _uiState.value.accountState == UiRequestState.Loading
        profileJob?.cancel()
        _uiState.update {
            if (it.accountState != UiRequestState.Loading) it
            else it.copy(accountState = if (it.account != null) UiRequestState.Success else UiRequestState.Idle)
        }
    }

    private fun List<Voice>.resolveVoiceId(savedId: String): String =
        if (any { it.id == savedId }) savedId else defaultVoiceId() ?: savedId

    private fun appError(error: Exception, message: String): AppException {
        if (error is AppException) return error
        Log.e("AccountVM", message, error)
        return AppException.Unknow
    }

    private data class UploadedAvatar(val accountId: String, val uri: Uri, val id: String)
    private class ProfileImageException(val messageRes: Int) : Exception()
}
