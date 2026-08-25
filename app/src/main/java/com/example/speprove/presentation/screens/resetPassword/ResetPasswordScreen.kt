package com.example.speprove.presentation.screens.resetPassword

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.screens.resetPassword.components.ResetPasswordBody

@Composable
fun ResetPasswordScreen(
    resetToken: String,
    resetPasswordVM: ResetPasswordVM = hiltViewModel(),
    onResetPasswordSuccess: () -> Unit
){
    val uiState by resetPasswordVM.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(resetToken) {
        resetPasswordVM.setResetToken(resetToken)
    }

    LaunchedEffect(uiState.isResetSuccess) {
        if (uiState.isResetSuccess) {
            onResetPasswordSuccess()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .pointerInput(Unit){
                    detectTapGestures(
                        onTap = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ){

            ResetPasswordBody(
                onNewPasswordChange = resetPasswordVM::onNewPasswordChange,
                onConfirmPasswordChange = resetPasswordVM::onConfirmPasswordChange,
                validateNewPassword = resetPasswordVM::validateNewPassword,
                validateConfirmPassword = resetPasswordVM::validateConfirmPassword,
                onResetPassword = resetPasswordVM::resetPassword,
                state = uiState
            )
            if(uiState.isLoading){
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ){
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

    }
}