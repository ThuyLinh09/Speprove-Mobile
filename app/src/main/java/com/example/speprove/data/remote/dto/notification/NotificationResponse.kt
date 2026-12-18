package com.example.speprove.data.remote.dto.notification

import com.example.speprove.domain.models.notification.NotificationRefType

data class NotificationResponse(
    val id: String?,
    val title: String?,
    val body: String?,
    val createdAt: String?,
    val readAt: String?,
    val refType: NotificationRefType?,
    val refId: String?,
    val type: String? = null
)

data class UnreadCountResponse(val count: Int?)

data class RegisterNotificationDevice(val fid: String, val deviceId: String, val platform: String = "ANDROID")

data class RemoveNotificationDevice(val fid: String)
