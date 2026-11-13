package com.example.speprove.domain.models.payment

import com.example.speprove.R
import com.google.gson.annotations.SerializedName

enum class PaymentMethod(
    val displayName: Int
) {
    @SerializedName("bank_transfer")
    BANK_TRANSFER(
        displayName = R.string.payment_bank_transfer
    ),
}