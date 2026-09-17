package com.example.speprove.presentation.common

import com.example.speprove.domain.exception.AppException

sealed interface UiRequestState {
    data object Idle : UiRequestState
    data object Loading : UiRequestState
    data object Success : UiRequestState
    data class Error(val exception: AppException) : UiRequestState
}