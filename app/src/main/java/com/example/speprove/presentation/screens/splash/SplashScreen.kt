package com.example.speprove.presentation.screens.splash

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.components.AppBrand
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onNavigateToMain: () -> Unit,
    onNavigateToLogin: () -> Unit,
    splashVM: SplashVM = hiltViewModel()
) {
    val state by splashVM.uiState.collectAsStateWithLifecycle()
    var showLoading by remember(state) { mutableStateOf(false) }
    LaunchedEffect(state) {
        when (state) {
            SplashUiState.Main -> onNavigateToMain()
            SplashUiState.Login -> onNavigateToLogin()
            SplashUiState.Loading -> {
                delay(400)
                showLoading = true
            }
            is SplashUiState.Error -> Unit
        }
    }
    SplashContent(state, showLoading, onRetry = splashVM::retry)
}

@Composable
private fun SplashContent(state: SplashUiState, showLoading: Boolean = true, onRetry: () -> Unit) {
    val logoSize = dimensionResource(R.dimen.splash_logo_size)
    val logoHeight = with(LocalDensity.current) { logoSize.roundToPx() }
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val verticalPadding = maxOf(24.dp, insets.calculateTopPadding(), insets.calculateBottomPadding())
    val logoAlignment = Alignment.Vertical { height, space ->
        minOf((space - logoHeight) / 2, space - height).coerceAtLeast(0)
    }
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(32.dp, logoAlignment)
    ) {
        AppBrand(logoSize = logoSize, showTagline = true)
        when {
            state is SplashUiState.Error -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.splash_auth_error),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(ErrorMessageProvider.get(state.exception)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            state == SplashUiState.Loading && showLoading -> Row(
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
        }
    }
}

@Preview(name = "Light", widthDp = 393, heightDp = 852)
@Preview(name = "Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SplashPreview() {
    SpeproveTheme { SplashContent(SplashUiState.Loading, onRetry = {}) }
}

@Preview(name = "Error", widthDp = 320, heightDp = 568, fontScale = 1.2f)
@Composable
private fun SplashErrorPreview() {
    SpeproveTheme { SplashContent(SplashUiState.Error(AppException.NetworkUnavailable), onRetry = {}) }
}
