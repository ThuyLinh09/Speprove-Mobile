package com.example.speprove.domain.models.payment

enum class PaymentStatus(val value: String) {
    PENDING("pending"),
    SUCCESS("success"),
    CANCELED("canceled"),
    EXPIRED("expired")
}
