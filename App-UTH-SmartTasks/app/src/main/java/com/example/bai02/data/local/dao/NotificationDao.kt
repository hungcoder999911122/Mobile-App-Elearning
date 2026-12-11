package com.example.bai02.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.bai02.data.local.entity.NotificationEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO thao tác dữ liệu bảng notifications.
 */
@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeAllNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE ownerId = :ownerId ORDER BY createdAt DESC")
    fun observeNotificationsByOwner(ownerId: String): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isUnread = 1")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE isUnread = 1 AND ownerId = :ownerId")
    fun observeUnreadCountByOwner(ownerId: String): Flow<Int>

    @Query("SELECT * FROM notifications WHERE eventKey = :eventKey LIMIT 1")
    suspend fun findByEventKey(eventKey: String): NotificationEntity?

    @Upsert
    suspend fun upsertNotification(notification: NotificationEntity)

    @Upsert
    suspend fun upsertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isUnread = 0 WHERE id = :notificationId")
    suspend fun markAsRead(notificationId: String)

    @Query("UPDATE notifications SET isUnread = 0 WHERE isUnread = 1")
    suspend fun markAllAsRead()

    @Query("UPDATE notifications SET isUnread = 0 WHERE isUnread = 1 AND ownerId = :ownerId")
    suspend fun markAllAsReadByOwner(ownerId: String)

    @Query("DELETE FROM notifications WHERE id = :notificationId")
    suspend fun deleteNotificationById(notificationId: String)

    @Query("DELETE FROM notifications WHERE ownerId = :ownerId")
    suspend fun deleteByOwner(ownerId: String)
}

