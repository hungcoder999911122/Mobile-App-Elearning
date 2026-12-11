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

    fun observeNotifications(ownerId: String): Flow<List<NotificationItem>> = notificationsFlow
    fun observeUnreadCount(ownerId: String): Flow<Int> = unreadCountFlow

    suspend fun addNotification(item: NotificationItem)
    suspend fun upsertByEventKey(item: NotificationItem) { addNotification(item) }
    suspend fun markAsRead(notificationId: String)
    suspend fun markAllAsRead()
    suspend fun markAllAsRead(ownerId: String) { markAllAsRead() }
    suspend fun clearOwnerNotifications(ownerId: String) {}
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

    override fun observeNotifications(ownerId: String): Flow<List<NotificationItem>> =
        notificationDao.observeNotificationsByOwner(ownerId).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeUnreadCount(ownerId: String): Flow<Int> =
        notificationDao.observeUnreadCountByOwner(ownerId)

    override suspend fun addNotification(item: NotificationItem) {
        notificationDao.upsertNotification(item.toEntity())
    }

    override suspend fun upsertByEventKey(item: NotificationItem) {
        val key = item.eventKey
        if (key.isNullOrBlank()) {
            addNotification(item)
            return
        }
        val existing = notificationDao.findByEventKey(key)
        if (existing == null) {
            notificationDao.upsertNotification(item.toEntity())
        } else {
            notificationDao.upsertNotification(
                existing.copy(
                    title = item.title,
                    message = item.message,
                    timeText = item.timeText,
                    createdAt = item.createdAt,
                    isUnread = item.isUnread,
                    relatedTaskId = item.relatedTaskId ?: existing.relatedTaskId
                )
            )
        }
    }

    override suspend fun markAsRead(notificationId: String) {
        notificationDao.markAsRead(notificationId)
    }

    override suspend fun markAllAsRead() {
        notificationDao.markAllAsRead()
    }

    override suspend fun markAllAsRead(ownerId: String) {
        notificationDao.markAllAsReadByOwner(ownerId)
    }

    override suspend fun clearOwnerNotifications(ownerId: String) {
        notificationDao.deleteByOwner(ownerId)
    }
}

