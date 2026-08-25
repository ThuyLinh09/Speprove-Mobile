package com.example.speprove.presentation.screens.forgotPassword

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
import com.example.speprove.presentation.screens.forgotPassword.components.ForgotPasswordBody

@Composable
fun ForgotPasswordScreen(
    onSendSuccess: (String) -> Unit,
    forgotPasswordVM: ForgotPasswordVM = hiltViewModel(),
    onNavigateToLogin: () -> Unit
) {
    val uiState by forgotPasswordVM.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(uiState.isSendSuccess) {
        if(uiState.isSendSuccess){
            onSendSuccess(uiState.email)
        }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) {paddingValues ->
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
            ForgotPasswordBody(
                state = uiState,
                onEmailChange = forgotPasswordVM:: onEmailChange,
                validateEmail = forgotPasswordVM:: validateEmail,
                onSend = forgotPasswordVM:: send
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