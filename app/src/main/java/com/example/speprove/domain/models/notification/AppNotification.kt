package com.example.speprove.domain.models.notification

enum class NotificationRefType(val value: String) {
    PAYMENT("payment"), MOCK_TEST("mock_test"), ATTEMPT("attempt"), SYSTEM("system")
}

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: String,
    val unread: Boolean,
    val refType: NotificationRefType?,
    val refId: String?,
    val refunded: Boolean = false
) {
    val opensBalance get() = refunded || refType == NotificationRefType.PAYMENT
    val resultId get() = refId?.takeIf { !refunded && refType == NotificationRefType.MOCK_TEST }
}
