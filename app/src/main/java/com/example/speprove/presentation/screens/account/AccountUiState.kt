package com.example.speprove.presentation.screens.account

import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.presentation.common.UiRequestState

sealed interface AccountRequestState {
    data object Idle : AccountRequestState
    data object Loading : AccountRequestState
    data object Success : AccountRequestState
    data class Error(val message: String) : AccountRequestState
}
data class BalanceTransaction(
    val id: String,
    val label: String,
    val amount: Int,
    val balanceAfter: Int,
    val createdAt: String
)

data class MockTestHistoryItem(
    val id: String,
    val partLabel: String,
    val score: Double?,
    val createdAt: String
)


data class AccountUiState(
    val account: Account?= null,
    val accountState: UiRequestState = UiRequestState.Idle,
    val requestState: UiRequestState = UiRequestState.Idle,

    val voices: List<Voice> = emptyList(),
    val selectedVoiceId: String = "",
    val voiceState: UiRequestState = UiRequestState.Idle,

    val mockTestHistory: List<MockTestHistoryItem> = emptyList(),
    val mockTestHistoryState: AccountRequestState = AccountRequestState.Idle,

    val balanceTransactions: List<BalanceTransaction> = emptyList(),
    val balanceState: AccountRequestState = AccountRequestState.Idle,

    val snackbarMessage: String? = null,
)
