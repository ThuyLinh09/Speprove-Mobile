package com.example.speprove.presentation.screens.login

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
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
import com.example.speprove.presentation.screens.login.components.LoginBody

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    loginVM: LoginVM = hiltViewModel(),
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onContinueAsGuest: (() -> Unit)? = null
){
    val uiState by loginVM.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val launchGoogleSignIn = rememberGoogleSignInLauncher(
        onTokenReceived = loginVM::loginWithGoogle,
        onFailure = loginVM::googleSignInFailed
    )
    LaunchedEffect(uiState.loginState) {
        if (uiState.loginState is UiRequestState.Success) {
            onLoginSuccess()
        }
    }
    Scaffold(Modifier.fillMaxSize(), contentWindowInsets = WindowInsets(0, 0, 0, 0)) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .pointerInput(Unit){
                    detectTapGestures (
                        onTap = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ){
            LoginBody(
                onEmailChange = loginVM::onEmailChange,
                onPasswordChange = loginVM::onPasswordChange,
                validateEmail = loginVM::validateEmail,
                validatePassword = loginVM::validatePassword,
                onLogin = loginVM::login,
                onGoogleLogin = launchGoogleSignIn,
                onNavigateToRegister = onNavigateToRegister,
                onNavigateToForgotPassword = onNavigateToForgotPassword,
                onContinueAsGuest = onContinueAsGuest?.takeUnless { uiState.loginState == UiRequestState.Loading },
                state = uiState
            )
            if(uiState.loginState == UiRequestState.Loading){
                AppLoadingOverlay()
            }
        }

    }
}
