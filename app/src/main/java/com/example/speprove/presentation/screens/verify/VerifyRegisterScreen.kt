package com.example.speprove.presentation.screens.verify

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.verify.components.VerifyRegisterBody

@Composable
fun VerifyRegisterScreen(
    email: String,
    resendAvailableAt: Long,
    verifyRegisterVM: VerifyRegisterVM = hiltViewModel(),
    onVerifyRegisterSuccess: () -> Unit,
    onRestartRegistration: () -> Unit
){
    LaunchedEffect(email, resendAvailableAt) {
        verifyRegisterVM.setEmail(email, resendAvailableAt)
    }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val uiState by verifyRegisterVM.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    LaunchedEffect(uiState.verifyState) {
        if (uiState.verifyState == UiRequestState.Success) {
            onVerifyRegisterSuccess()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxWidth()
    ) {paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ){
            VerifyRegisterBody(
                focusRequester = focusRequester,
                state = uiState,
                onOtpChange = verifyRegisterVM::onOtpChange,
                onVerify = verifyRegisterVM::verify,
                onResend = verifyRegisterVM::resendOtp,
                onRestartRegistration = onRestartRegistration
            )
            if (uiState.verifyState == UiRequestState.Loading || uiState.resendState == UiRequestState.Loading) {
                AppLoadingOverlay()
            }
        }

    }


}
