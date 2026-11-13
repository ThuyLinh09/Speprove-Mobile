package com.example.speprove.domain.models.payment

import com.google.gson.annotations.SerializedName

enum class PaymentStatus(
    val displayName: String
) {
    @SerializedName("pending")
    PENDING("Đang chờ thanh toán"),

    @SerializedName("success")
    SUCCESS("Thành công"),

    @SerializedName("failed")
    FAILED("Thất bại"),

    @SerializedName("canceled")
    CANCELED("Đã hủy"),

    @SerializedName("expired")
    EXPIRED("Đã hết hạn")
}