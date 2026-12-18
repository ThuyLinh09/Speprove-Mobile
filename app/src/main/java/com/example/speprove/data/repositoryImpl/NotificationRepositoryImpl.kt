package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.notification.NotificationMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.data.remote.socket.socketUpdates
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.notification.AppNotification
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.repository.NotificationRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

class NotificationRepositoryImpl @Inject constructor(
    private val api: ApiInterface
) : NotificationRepository {
    override suspend fun getNotifications(page: Int, limit: Int, unreadOnly: Boolean): Page<AppNotification> =
        ApiRequest.requirePage(NotificationMapper) {
            api.getNotifications(ListQuery(page, limit).toQueryMap(), unreadOnly.takeIf { it })
        }

    override suspend fun getUnreadCount(): Int =
        ApiRequest.requireData { api.getUnreadNotificationCount() }.count?.takeIf { it >= 0 }
            ?: throw AppException.InvalidServerResponse

    override suspend fun markRead(id: String): AppNotification =
        NotificationMapper.toDomain(ApiRequest.requireData { api.markNotificationRead(id) })

    override suspend fun markAllRead() = ApiRequest.requireSuccess { api.markAllNotificationsRead() }

    override fun updates(): Flow<Unit> =
        api.socketUpdates("notification:new", connected = Unit) { Unit }
            .catch { error -> if (error !is AppException) throw error }
}
