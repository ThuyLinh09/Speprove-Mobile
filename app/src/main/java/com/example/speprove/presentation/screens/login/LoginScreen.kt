package com.example.speprove.presentation.screens.login

import android.util.Log
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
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
import com.example.speprove.BuildConfig
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    loginVM: LoginVM = hiltViewModel(),
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit
){
    val uiState by loginVM.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    LaunchedEffect(uiState.loginState) {
        if (uiState.loginState is UiRequestState.Success) {
            onLoginSuccess()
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
                onGoogleLogin = {
                    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
                        loginVM.googleSignInFailed()
                    } else {
                        coroutineScope.launch {
                            try {
                                val googleOption = GetGoogleIdOption.Builder()
                                    .setFilterByAuthorizedAccounts(false)
                                    .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                                    .build()
                                val request = GetCredentialRequest.Builder()
                                    .addCredentialOption(googleOption)
                                    .build()
                                val result = CredentialManager.create(context)
                                    .getCredential(context, request)
                                val googleCredential = GoogleIdTokenCredential
                                    .createFrom(result.credential.data)
                                loginVM.loginWithGoogle(googleCredential.idToken)
                            } catch (e: GetCredentialCancellationException) {
                                Log.e("GoogleLogin", "User cancelled: ${e.message}", e)
                                loginVM.googleSignInCancelled()
                            } catch (e: Exception) {
                                Log.e("GoogleLogin", "Error: ${e.javaClass.name}", e)
                                Log.e("GoogleLogin", "Message: ${e.message}", e)
                                loginVM.googleSignInFailed()
                            }
                        }
                    }
                },
                onNavigateToRegister = onNavigateToRegister,
                onNavigateToForgotPassword = onNavigateToForgotPassword,
                state = uiState
            )
            if(uiState.loginState == UiRequestState.Loading){
                AppLoadingOverlay()
            }
        }

    }
}
