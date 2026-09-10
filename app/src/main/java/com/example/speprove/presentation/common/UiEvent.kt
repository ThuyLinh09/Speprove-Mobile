package com.example.speprove.presentation.common

sealed interface UiEvent {

    data class ShowMessage(
        val message: String
    ) : UiEvent
}