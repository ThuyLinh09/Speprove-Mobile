package com.example.speprove.domain.repository

import com.example.speprove.domain.models.notification.AppNotification
import com.example.speprove.domain.models.pagination.Page
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    suspend fun getNotifications(page: Int, limit: Int, unreadOnly: Boolean): Page<AppNotification>
    suspend fun getUnreadCount(): Int
    suspend fun markRead(id: String): AppNotification
    suspend fun markAllRead()
    fun updates(): Flow<Unit>
}
