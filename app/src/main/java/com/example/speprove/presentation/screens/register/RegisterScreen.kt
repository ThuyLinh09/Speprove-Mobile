package com.example.speprove.presentation.screens.register

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.login.rememberGoogleSignInLauncher
import com.example.speprove.presentation.screens.register.components.RegisterBody

@Composable
fun RegisterScreen(
    registerVM: RegisterVM = hiltViewModel(),
    onRegisterSuccess: (String, Long) -> Unit,
    onGoogleLoginSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {

    val uiState by registerVM.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val launchGoogleSignIn = rememberGoogleSignInLauncher(
        onTokenReceived = registerVM::loginWithGoogle,
        onFailure = registerVM::googleSignInFailed
    )

    LaunchedEffect(uiState.registerState) {
        if (uiState.registerState == UiRequestState.Success) {
            if (uiState.signedInWithGoogle) onGoogleLoginSuccess()
            else onRegisterSuccess(uiState.email, uiState.otpResendAvailableAt)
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

            RegisterBody(
                onFullNameChange = registerVM::onFullNameChange,
                onEmailChange = registerVM::onEmailChange,
                onPasswordChange = registerVM::onPasswordChange,
                onConfirmPasswordChange = registerVM::onConfirmPasswordChange,
                validateFullName = registerVM::validateFullName,
                validateEmail = registerVM::validateEmail,
                validatePassword = registerVM::validatePassword,
                validateConfirmPassword = registerVM::validateConfirmPassword,
                onRegister = registerVM::register,
                onGoogleLogin = launchGoogleSignIn,
                state = uiState,
                onNavigateToLogin = onNavigateToLogin
            )
            if(uiState.registerState == UiRequestState.Loading){
                AppLoadingOverlay()
            }
        }

    }
}
