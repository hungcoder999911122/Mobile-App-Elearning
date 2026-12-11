package com.example.bai02.data.repository

import com.example.bai02.data.local.dao.NotificationDao
import com.example.bai02.data.local.mapper.toDomain
import com.example.bai02.data.local.mapper.toEntity
import com.example.bai02.data.model.NotificationItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Interface quản lý lịch sử thông báo (giúp tách biệt DAO khi viết Unit Test).
 */
interface NotificationRepository {
    val notificationsFlow: Flow<List<NotificationItem>>
    val unreadCountFlow: Flow<Int>

    suspend fun addNotification(item: NotificationItem)
    suspend fun markAsRead(notificationId: String)
    suspend fun markAllAsRead()
}

/**
 * Triển khai lưu trữ lịch sử thông báo bền vững bằng Room NotificationDao.
 */
class RoomNotificationRepository(
    private val notificationDao: NotificationDao
) : NotificationRepository {

    override val notificationsFlow: Flow<List<NotificationItem>> =
        notificationDao.observeAllNotifications().map { entities ->
            entities.map { it.toDomain() }
        }

    override val unreadCountFlow: Flow<Int> = notificationDao.observeUnreadCount()

    override suspend fun addNotification(item: NotificationItem) {
        notificationDao.upsertNotification(item.toEntity())
    }

    override suspend fun markAsRead(notificationId: String) {
        notificationDao.markAsRead(notificationId)
    }

    override suspend fun markAllAsRead() {
        notificationDao.markAllAsRead()
    }
}

