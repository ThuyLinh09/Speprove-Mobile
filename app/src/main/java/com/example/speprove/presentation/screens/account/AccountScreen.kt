package com.example.speprove.presentation.screens.account

import android.widget.Toast
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.account.components.AccountBody
import com.example.speprove.presentation.screens.account.components.EditProfileDialog
import com.example.speprove.presentation.screens.account.components.LogoutConfirmationDialog
import com.example.speprove.presentation.screens.account.components.MicrophoneSettingsDialog
import com.example.speprove.presentation.screens.account.components.PasswordDialog
import com.example.speprove.presentation.screens.account.components.VoiceSelectionDialog
import com.example.speprove.presentation.widget.requestLearningPathWidget

@Composable
fun AccountScreen(
    onLogout: () -> Unit,
    onMockTestHistory: () -> Unit,
    onBalanceHistory: () -> Unit,
    onPayment: () -> Unit = {},
    accountVM: AccountVM = hiltViewModel(),
    isGuest: Boolean = false,
    targetBand: Double? = null
) {
    val state by accountVM.uiState.collectAsStateWithLifecycle()
    if (isGuest || state.logoutState == UiRequestState.Success) {
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            val message = when (val password = state.passwordState) {
                UiRequestState.Success -> R.string.account_password_sign_in
                is UiRequestState.Error -> ErrorMessageProvider.get(password.exception)
                else -> null
            }
            if (state.logoutState == UiRequestState.Success && message != null) {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
            onLogout()
        }
        AppLoadingOverlay()
        return
    }

    val account = state.account
    val snackbarHostState = remember { SnackbarHostState() }
    LifecycleStartEffect(accountVM) {
        accountVM.loadProfile()
        onStopOrDispose { accountVM.cancelProfileLoad() }
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            accountVM.dismissSnackbar()
        }
    }

    var showVoiceDialog by rememberSaveable { mutableStateOf(false) }
    var showMicrophoneDialog by rememberSaveable { mutableStateOf(false) }
    var showEditProfile by rememberSaveable { mutableStateOf(false) }
    var showLogoutConfirmation by remember { mutableStateOf(false) }
    var showPasswordDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.profileUpdateState) {
        if (state.profileUpdateState == UiRequestState.Success) {
            showEditProfile = false
            accountVM.resetProfileUpdateState()
        }
    }
    LaunchedEffect(state.passwordState) {
        if (state.passwordState == UiRequestState.Success && state.logoutState != UiRequestState.Success) {
            showPasswordDialog = false
            accountVM.resetPasswordState()
        }
    }
    LaunchedEffect(state.voiceUpdateState) {
        if (state.voiceUpdateState == UiRequestState.Success) {
            showVoiceDialog = false
            accountVM.resetVoiceUpdateState()
        }
    }
    val context = LocalContext.current
    AccountBody(
        state = state,
        targetBand = targetBand,
        snackbarHostState = snackbarHostState,
        onEditProfile = { showEditProfile = true },
        onChangePassword = { showPasswordDialog = true },
        onMicrophone = { showMicrophoneDialog = true },
        onChooseVoice = {
            accountVM.resetVoiceUpdateState()
            showVoiceDialog = true
        },
        onAddWidget = {
            if (!requestLearningPathWidget(context)) {
                Toast.makeText(context, R.string.widget_unsupported, Toast.LENGTH_LONG).show()
            }
        },
        onRetryProfile = accountVM::loadProfile,
        onMockTestHistory = onMockTestHistory,
        onBalanceHistory = onBalanceHistory,
        onPayment = onPayment,
        onLogout = { showLogoutConfirmation = true }
    )

    if (showPasswordDialog && account != null && state.passwordState != UiRequestState.Success) {
        key(account.hasPassword) {
            PasswordDialog(
                hasPassword = account.hasPassword,
                requestState = state.passwordState,
                onDismiss = {
                    showPasswordDialog = false
                    accountVM.resetPasswordState()
                },
                onClearError = accountVM::resetPasswordState,
                onConfirm = accountVM::changePassword
            )
        }
    }
    if (showMicrophoneDialog) {
        MicrophoneSettingsDialog(onDismiss = { showMicrophoneDialog = false })
    }
    if (showVoiceDialog && account != null) {
        VoiceSelectionDialog(
            state = state,
            onRetry = accountVM::loadVoices,
            onDismiss = { showVoiceDialog = false },
            onClearError = accountVM::resetVoiceUpdateState,
            onConfirm = accountVM::selectVoice,
            loadSample = accountVM::getVoiceSample
        )
    }
    if (showEditProfile && account != null) {
        EditProfileDialog(
            displayName = account.fullName,
            avatarUrl = account.avatarUrl,
            details = account.details,
            requestState = state.profileUpdateState,
            imageError = state.profileImageError,
            onAvatarChange = accountVM::resetProfileUpdateState,
            onDismiss = {
                showEditProfile = false
                accountVM.resetProfileUpdateState()
            },
            onConfirm = accountVM::updateProfile
        )
    }

    if (showLogoutConfirmation) {
        LogoutConfirmationDialog(
            onDismiss = {
                showLogoutConfirmation = false
            },
            onConfirm = {
                showLogoutConfirmation = false
                accountVM.logout()
            }
        )
    }
    if (state.logoutState == UiRequestState.Loading) {
        AppLoadingOverlay()
    }
}
