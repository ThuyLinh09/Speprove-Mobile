package com.example.speprove.presentation.screens.splash

import android.window.SplashScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.data.local.TokenStorage

@Composable
fun SplashScreen(
    onNavigateToMain: () -> Unit,
    onNavigateToLogin: () -> Unit,
    splashVM: SplashVM = hiltViewModel()
){
    val uiState by splashVM.uiState.collectAsStateWithLifecycle()

    val isLoggedIn = uiState.isLoggedIn

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn == true){
            onNavigateToMain()
        } else if (isLoggedIn == false){
            onNavigateToLogin()
        } else{
            splashVM.checkLoginStatus()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.Center

        ) {
            if (uiState.isLoading){
                AppLoadingOverlay()
            }
        }
    }
}
