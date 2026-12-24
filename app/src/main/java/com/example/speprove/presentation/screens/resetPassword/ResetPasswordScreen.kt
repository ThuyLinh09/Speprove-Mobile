package com.example.speprove.presentation.screens.resetPassword

import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.resetPassword.components.ResetPasswordBody
import com.example.speprove.presentation.screens.verify.VerifyVM

@Composable
fun ResetPasswordScreen(
    recoveryVM: VerifyVM,
    resetPasswordVM: ResetPasswordVM,
    onRestartRecovery: () -> Unit,
    onResetPasswordSuccess: () -> Unit
) {
    val resetToken = remember(recoveryVM) { recoveryVM.resetToken }
    if (resetToken.isNullOrBlank()) {
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            Toast.makeText(context, R.string.reset_password_expired, Toast.LENGTH_SHORT).show()
            onRestartRecovery()
        }
        return
    }

    val uiState by resetPasswordVM.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LifecycleResumeEffect(resetPasswordVM) {
        resetPasswordVM.resumeSession(recoveryVM.resetTokenExpiresAt)
        onPauseOrDispose { resetPasswordVM.pauseSession() }
    }

    LaunchedEffect(uiState.resetPasswordState, uiState.requiresNewCode) {
        if (uiState.requiresNewCode || uiState.resetPasswordState == UiRequestState.Loading) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
        if (uiState.resetPasswordState == UiRequestState.Success) {
            onResetPasswordSuccess()
        }
    }

    Scaffold(Modifier.fillMaxSize(), contentWindowInsets = WindowInsets(0, 0, 0, 0)) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
                }
        ) {
            ResetPasswordBody(
                state = uiState,
                onNewPasswordChange = resetPasswordVM::onNewPasswordChange,
                onConfirmPasswordChange = resetPasswordVM::onConfirmPasswordChange,
                validateNewPassword = resetPasswordVM::validateNewPassword,
                validateConfirmPassword = resetPasswordVM::validateConfirmPassword,
                onResetPassword = { resetPasswordVM.resetPassword(resetToken) },
                onRestartRecovery = onRestartRecovery
            )
            if (uiState.resetPasswordState == UiRequestState.Loading) {
                AppLoadingOverlay()
            }
        }
    }
}
