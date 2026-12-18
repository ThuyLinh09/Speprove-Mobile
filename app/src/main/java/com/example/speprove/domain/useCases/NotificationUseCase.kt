package com.example.speprove.domain.useCases

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.repository.NotificationRepository
import javax.inject.Inject

class NotificationUseCase @Inject constructor(private val repository: NotificationRepository) {
    suspend fun getNotifications(page: Int, limit: Int, unreadOnly: Boolean) =
        repository.getNotifications(page, limit, unreadOnly)

    suspend fun getUnreadCount(): Int = try {
        repository.getUnreadCount()
    } catch (error: AppException) {
        if (error.endsSession() || error == AppException.TokenMissing ||
            error == AppException.Unauthorized || error == AppException.Forbidden ||
            error is AppException.TooManyRequests
        ) throw error
        repository.getNotifications(page = 1, limit = 1, unreadOnly = true).pagination.total
    }

    suspend fun markRead(id: String) = repository.markRead(id)

    suspend fun markAllRead() = repository.markAllRead()

    fun updates() = repository.updates()
}
