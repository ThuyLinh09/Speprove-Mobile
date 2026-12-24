package com.example.speprove.presentation.screens.verify

import android.widget.Toast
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.domain.params.auth.OtpType
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.verify.components.VerifyBody

@Composable
fun VerifyScreen(
    email: String,
    type: OtpType,
    resendAvailableAt: Long,
    onContinue: () -> Unit,
    onRestartRegistration: (() -> Unit)? = null,
    verifyVM: VerifyVM = hiltViewModel()
) {
    val state by verifyVM.uiState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current

    LaunchedEffect(verifyVM, email, type, resendAvailableAt) {
        verifyVM.initialize(email, type, resendAvailableAt)
        if (verifyVM.uiState.value.canEdit) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    LaunchedEffect(state.requestState) {
        if (state.registrationClosed) {
            focusManager.clearFocus()
            keyboard?.hide()
        } else if (state.requestState == UiRequestState.Success) {
            if (type == OtpType.REGISTER) {
                Toast.makeText(context, R.string.register_success, Toast.LENGTH_SHORT).show()
            }
            onContinue()
        }
    }

    Scaffold(Modifier.fillMaxSize(), contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        Box(Modifier.padding(padding)) {
            VerifyBody(
                state = state,
                focusRequester = focusRequester,
                onOtpChange = verifyVM::onOtpChange,
                onVerify = when {
                    state.alreadyVerified -> onContinue
                    state.registrationExpired && onRestartRegistration != null -> onRestartRegistration
                    else -> verifyVM::verify
                },
                onResend = verifyVM::resendOtp
            )
        }
        if (state.requestState == UiRequestState.Loading) AppLoadingOverlay()
    }
}
