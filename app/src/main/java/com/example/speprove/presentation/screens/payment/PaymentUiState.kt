package com.example.speprove.presentation.screens.payment

import com.example.speprove.domain.models.payment.CreditPackage
import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.presentation.common.UiRequestState

data class PaymentUiState(
    val packages: List<CreditPackage> = emptyList(),
    val selectedId: String? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.BANK_TRANSFER,
    val payment: PaymentResult? = null,
    val packagesState: UiRequestState = UiRequestState.Idle,
    val createPaymentState: UiRequestState = UiRequestState.Idle,
    val paymentStatusState: UiRequestState = UiRequestState.Idle
)
