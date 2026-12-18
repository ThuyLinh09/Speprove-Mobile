package com.example.speprove.data.mapper.notification

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.notification.NotificationResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.notification.AppNotification

object NotificationMapper : BaseMapper<NotificationResponse, AppNotification> {
    override fun toDomain(response: NotificationResponse) = AppNotification(
        id = response.id?.takeIf { it.isNotBlank() } ?: throw AppException.InvalidServerResponse,
        title = response.title ?: throw AppException.InvalidServerResponse,
        body = response.body.orEmpty(),
        createdAt = response.createdAt.orEmpty(),
        unread = response.readAt == null,
        refType = response.refType,
        refId = response.refId?.takeIf { it.isNotBlank() },
        refunded = response.type == "assessment_failed_refunded"
    )
}
