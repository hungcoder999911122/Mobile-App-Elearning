package com.example.bai02

import com.example.bai02.data.local.dao.NotificationDao
import com.example.bai02.data.local.entity.NotificationEntity
import com.example.bai02.data.model.NotificationItem
import com.example.bai02.data.model.NotificationType
import com.example.bai02.data.model.NotificationUiState
import com.example.bai02.data.repository.RoomNotificationRepository
import com.example.bai02.worker.DeadlineCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeNotificationDao : NotificationDao {
    private val items = MutableStateFlow<List<NotificationEntity>>(emptyList())

    override fun observeAllNotifications(): Flow<List<NotificationEntity>> = items

    override fun observeNotificationsByOwner(ownerId: String): Flow<List<NotificationEntity>> =
        items.map { list -> list.filter { it.ownerId == ownerId } }

    override fun observeUnreadCount(): Flow<Int> =
        items.map { list -> list.count { it.isUnread } }

    override fun observeUnreadCountByOwner(ownerId: String): Flow<Int> =
        items.map { list -> list.count { it.isUnread && it.ownerId == ownerId } }

    override suspend fun findByEventKey(eventKey: String): NotificationEntity? =
        items.value.firstOrNull { it.eventKey == eventKey }

    override suspend fun upsertNotification(notification: NotificationEntity) {
        val current = items.value.toMutableList()
        val idx = current.indexOfFirst { it.id == notification.id }
        if (idx >= 0) current[idx] = notification else current.add(0, notification)
        items.value = current
    }

    override suspend fun upsertNotifications(notifications: List<NotificationEntity>) {
        notifications.forEach { upsertNotification(it) }
    }

    override suspend fun markAsRead(notificationId: String) {
        items.value = items.value.map { if (it.id == notificationId) it.copy(isUnread = false) else it }
    }

    override suspend fun markAllAsRead() {
        items.value = items.value.map { it.copy(isUnread = false) }
    }

    override suspend fun markAllAsReadByOwner(ownerId: String) {
        items.value = items.value.map { if (it.ownerId == ownerId) it.copy(isUnread = false) else it }
    }

    override suspend fun deleteNotificationById(notificationId: String) {
        items.value = items.value.filterNot { it.id == notificationId }
    }

    override suspend fun deleteByOwner(ownerId: String) {
        items.value = items.value.filterNot { it.ownerId == ownerId }
    }
}

class NotificationUnitTest {

    @Test
    fun sampleNotifications_containsExpectedInitialItemsAndUnreadState() {
        val state = NotificationUiState(notifications = NotificationItem.getSampleNotifications())

        assertFalse(state.isEmpty)
        assertEquals(4, state.notifications.size)
        assertTrue(state.hasUnread)
    }

    @Test
    fun markAllAsRead_marksEveryNotificationAsRead() {
        val initial = NotificationUiState(notifications = NotificationItem.getSampleNotifications())

        val updated = initial.markAllAsRead()

        assertFalse(updated.isEmpty)
        assertFalse(updated.hasUnread)
        assertTrue(updated.notifications.all { !it.isUnread })
    }

    @Test
    fun markAsRead_marksSingleNotificationAsRead() {
        val initial = NotificationUiState(notifications = NotificationItem.getSampleNotifications())

        val updated = initial.markAsRead("notif_1")

        assertFalse(updated.notifications.first { it.id == "notif_1" }.isUnread)
        assertTrue(updated.notifications.first { it.id == "notif_2" }.isUnread)
        assertTrue(updated.hasUnread)
    }

    @Test
    fun emptyNotifications_setsIsEmptyTrueAndHasUnreadFalse() {
        val emptyState = NotificationUiState(notifications = emptyList())

        assertTrue(emptyState.isEmpty)
        assertFalse(emptyState.hasUnread)
    }

    @Test
    fun deadlineCalculator_supportsCustomReminderOffsetsAndDisabled() {
        val deadline = 1_700_000_000_000L
        assertEquals(deadline - 30 * 60_000L, DeadlineCalculator.calculateReminderTimeMillis(deadline, 30))
        assertEquals(deadline - 1440 * 60_000L, DeadlineCalculator.calculateReminderTimeMillis(deadline, 1440))
        assertNull(DeadlineCalculator.calculateReminderTimeMillis(deadline, -1))
    }

    @Test
    fun roomNotificationRepository_deduplicatesByEventKeyAndClearsGuestOnly() = runBlocking {
        val dao = FakeNotificationDao()
        val repo = RoomNotificationRepository(dao)

        val key = "achievement_2026-12-11_uid_1"
        repo.upsertByEventKey(
            NotificationItem(
                id = "n1",
                type = NotificationType.GREAT_JOB,
                title = "Làm tốt lắm!",
                message = "Bạn đã xong 1 việc trong hôm nay.",
                timeText = "10:00",
                isUnread = true,
                ownerId = "uid_1",
                eventKey = key
            )
        )
        repo.upsertByEventKey(
            NotificationItem(
                id = "n2",
                type = NotificationType.GREAT_JOB,
                title = "Làm tốt lắm!",
                message = "Bạn đã xong 2 việc trong hôm nay.",
                timeText = "11:00",
                isUnread = true,
                ownerId = "uid_1",
                eventKey = key
            )
        )
        repo.upsertByEventKey(
            NotificationItem(
                id = "g1",
                type = NotificationType.REMINDER,
                title = "Nhắc việc",
                message = "Guest task",
                timeText = "12:00",
                isUnread = true,
                ownerId = "guest",
                eventKey = "guest_1"
            )
        )

        val userList = repo.observeNotifications("uid_1").first()
        assertEquals(1, userList.size)
        assertEquals("Bạn đã xong 2 việc trong hôm nay.", userList.first().message)

        repo.clearOwnerNotifications("guest")
        assertTrue(repo.observeNotifications("guest").first().isEmpty())
        assertEquals(1, repo.observeNotifications("uid_1").first().size)
    }
}

