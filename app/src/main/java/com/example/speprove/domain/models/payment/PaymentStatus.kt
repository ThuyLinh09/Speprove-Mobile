package com.example.speprove.domain.models.payment

import com.google.gson.annotations.SerializedName

enum class PaymentStatus {
    @SerializedName("pending")
    PENDING,

    @SerializedName("success")
    SUCCESS,

    @SerializedName("canceled")
    CANCELED,

    @SerializedName("expired")
    EXPIRED
}
