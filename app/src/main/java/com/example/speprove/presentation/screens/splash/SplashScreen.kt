package com.example.speprove.presentation.screens.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppBrand
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun SplashScreen(
    onNavigateToMain: () -> Unit,
    onNavigateToLogin: () -> Unit,
    splashVM: SplashVM = hiltViewModel()
) {
    val uiState by splashVM.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(splashVM) {
        splashVM.checkLoginStatus()
    }
    LaunchedEffect(uiState.authState, uiState.isLoggedIn) {
        if (uiState.authState != UiRequestState.Success) return@LaunchedEffect
        when (uiState.isLoggedIn) {
            true -> onNavigateToMain()
            false -> onNavigateToLogin()
            null -> Unit
        }
    }
    Scaffold { padding ->
        SplashContent(
            authState = uiState.authState,
            onRetry = splashVM::checkLoginStatus,
            modifier = Modifier.padding(padding)
        )
    }
}

@Composable
private fun SplashContent(
    authState: UiRequestState,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppBrand(logoSize = 112.dp, showTagline = true)
            Spacer(Modifier.height(40.dp))
            Box(modifier = Modifier.heightIn(min = 32.dp), contentAlignment = Alignment.Center) {
                when (authState) {
                    UiRequestState.Idle, UiRequestState.Loading -> Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            stringResource(R.string.splash_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    is UiRequestState.Error -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            stringResource(R.string.splash_auth_error),
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            stringResource(ErrorMessageProvider.get(authState.exception)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                    }
                    UiRequestState.Success -> Unit
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Splash - Light")
@Composable
private fun SplashLightPreview() {
    SpeproveTheme(darkTheme = false) { SplashContent(authState = UiRequestState.Loading) }
}

@Preview(showBackground = true, name = "Splash - Dark")
@Composable
private fun SplashDarkPreview() {
    SpeproveTheme(darkTheme = true) { SplashContent(authState = UiRequestState.Loading) }
}

@Preview(showBackground = true, name = "Splash - Error")
@Composable
private fun SplashErrorPreview() {
    SpeproveTheme { SplashContent(authState = UiRequestState.Error(AppException.Unknow)) }
}
