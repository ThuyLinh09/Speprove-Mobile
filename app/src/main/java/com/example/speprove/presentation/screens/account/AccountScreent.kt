package com.example.speprove.presentation.screens.account

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.account.components.AccountBody
import com.example.speprove.presentation.screens.account.components.EditProfileDialog
import com.example.speprove.presentation.screens.account.components.LogoutConfirmationDialog
import com.example.speprove.presentation.screens.account.components.PasswordDialog
import com.example.speprove.presentation.screens.account.components.VoiceSelectionDialog

@Composable
fun AccountScreen(
    onLogout: () -> Unit,
    onMockTestHistory: () -> Unit,
    onBalanceHistory: () -> Unit,
    onPayment: () -> Unit = {},
    accountVM: AccountVM = hiltViewModel()
) {
    val state by accountVM.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.logoutState) {
        if (state.logoutState == UiRequestState.Success) onLogout()
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            accountVM.dismissSnackbar()
        }
    }

    var showVoiceDialog by rememberSaveable { mutableStateOf(false) }
    var showEditProfile by rememberSaveable { mutableStateOf(false) }
    var showLogoutConfirmation by remember { mutableStateOf(false) }
    var showPasswordDialog by rememberSaveable {
        mutableStateOf(false)
    }
    LaunchedEffect(state.profileUpdateState) {
        if (state.profileUpdateState == UiRequestState.Success) {
            showEditProfile = false
            accountVM.resetProfileUpdateState()
        }
    }
    LaunchedEffect(state.passwordState) {
        if (state.passwordState == UiRequestState.Success) {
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
    AccountBody(
        state = state,
        snackbarHostState = snackbarHostState,
        onEditProfile = {
            accountVM.resetProfileUpdateState()
            showEditProfile = true
        },
        onChangePassword = {
            accountVM.resetPasswordState()
            showPasswordDialog = true
        },
        onChooseVoice = {
            accountVM.resetVoiceUpdateState()
            showVoiceDialog = true
        },
        onRetryProfile = accountVM::loadProfile,
        onMockTestHistory = onMockTestHistory,
        onBalanceHistory = onBalanceHistory,
        onPayment = onPayment,
        onLogout = { showLogoutConfirmation = true }
    )

    if (showPasswordDialog) {
        PasswordDialog(
            hasPassword = state.account?.hasPassword ?: false,
            requestState = state.passwordState,
            onDismiss = {
                showPasswordDialog = false
            },
            onConfirm = { currentPassword, newPassword, confirmPassword ->
                accountVM.changePassword(
                    currentPassword = currentPassword,
                    newPassword = newPassword,
                    confirmPassword = confirmPassword
                )
            }
        )
    }
    if (showVoiceDialog) {
        VoiceSelectionDialog(
            state = state,
            onRetry = accountVM::loadVoices,
            onDismiss = { showVoiceDialog = false },
            onConfirm = {
                accountVM.selectVoice(it)
            }
        )
    }


    if (showEditProfile) {
        EditProfileDialog(
            displayName = state.account?.fullName.orEmpty(),
            avatarUrl = state.account?.avatarUrl,
            requestState = state.profileUpdateState,
            imageError = state.profileImageError,
            onDismiss = { showEditProfile = false },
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
