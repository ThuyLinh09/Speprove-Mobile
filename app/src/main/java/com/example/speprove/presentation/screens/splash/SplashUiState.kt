package com.example.speprove.presentation.screens.splash

import com.example.speprove.presentation.common.UiRequestState

data class SplashUiState(
    val authState: UiRequestState = UiRequestState.Idle,
    val isLoggedIn: Boolean? = null
)
