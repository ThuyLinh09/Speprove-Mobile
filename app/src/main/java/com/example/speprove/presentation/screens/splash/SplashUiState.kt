package com.example.speprove.presentation.screens.splash

import com.example.speprove.domain.exception.AppException

sealed interface SplashUiState {
    data object Loading : SplashUiState
    data object Login : SplashUiState
    data object Main : SplashUiState
    data class Error(val exception: AppException) : SplashUiState
}
