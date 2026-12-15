package com.example.speprove.presentation.screens.account

import com.example.speprove.R
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.presentation.common.UiRequestState

internal const val MAX_DISPLAY_NAME_LENGTH = 56
internal const val MAX_AVATAR_SIZE_MB = 5

internal fun accountPasswordError(value: String): Int? = when {
    value.length !in 8..72 || value.none { it in 'a'..'z' || it in 'A'..'Z' } ||
        value.none { it in '0'..'9' } || '_' in value -> R.string.account_password_rule
    value.toByteArray(Charsets.UTF_8).size > 72 -> R.string.account_password_bytes
    else -> null
}

data class AccountUiState(
    val account: Account? = null,
    val accountState: UiRequestState = UiRequestState.Idle,
    val profileUpdateState: UiRequestState = UiRequestState.Idle,
    val passwordState: UiRequestState = UiRequestState.Idle,
    val voiceUpdateState: UiRequestState = UiRequestState.Idle,
    val profileImageError: Int? = null,
    val logoutState: UiRequestState = UiRequestState.Idle,

    val voices: List<Voice> = emptyList(),
    val selectedVoiceId: String = "",
    val voiceState: UiRequestState = UiRequestState.Idle,

    val snackbarMessage: String? = null,
)
