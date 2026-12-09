package com.example.bai02

import com.example.bai02.data.local.AppSettings
import com.example.bai02.data.local.RoomConverters
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.ThemeMode
import com.example.bai02.data.local.entity.NotificationEntity
import com.example.bai02.data.local.mapper.toDomain
import com.example.bai02.data.local.mapper.toEntity
import com.example.bai02.data.model.NotificationItem
import com.example.bai02.data.model.NotificationType
import com.example.bai02.data.model.Subtask
import com.example.bai02.data.model.Task
import com.example.bai02.data.model.TaskCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsAndLocalStorageUnitTest {

    @Test
    fun appSettings_hasExpectedDefaults() {
        val defaults = AppSettings()
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertEquals("#2196F3", defaults.accentColorHex)
        assertEquals("vi", defaults.languageCode)
        assertTrue(defaults.notifyReminder15m)
        assertTrue(defaults.notifySound)
        assertFalse(defaults.notifyDailySummary)
    }

    @Test
    fun settingsValidation_fallbacksToDefaultOnInvalidInput() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromValue(" dark "))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue("INVALID_MODE"))

        assertEquals("#9C27B0", SettingsManager.normalizeAccentColor(" #9c27b0 "))
        assertEquals("#2196F3", SettingsManager.normalizeAccentColor("#000000"))

        assertEquals("en", SettingsManager.normalizeLanguageCode(" EN "))
        assertEquals("vi", SettingsManager.normalizeLanguageCode("fr"))
    }

    @Test
    fun roomConverters_roundTripsSubtasksAndHandlesInvalidJson() {
        val converters = RoomConverters()
        val subtasks = listOf(
            Subtask(id = "s1", title = "Đọc tài liệu", isCompleted = true),
            Subtask(id = "s2", title = "Làm bài tập", isCompleted = false)
        )

        val json = converters.fromSubtaskList(subtasks)
        assertEquals(subtasks, converters.toSubtaskList(json))

        assertTrue(converters.toSubtaskList("").isEmpty())
        assertTrue(converters.toSubtaskList("not_valid_json").isEmpty())
    }

    @Test
    fun localMappers_convertTaskCategoryAndNotificationCorrectly() {
        val task = Task(
            id = "t1",
            title = "Ôn tập Room",
            category = TaskCategory.HOC_TAP,
            time = "14:00",
            date = "2026-12-09",
            isUrgent = true,
            isCompleted = false,
            note = "Ghi chú",
            subtasks = listOf(Subtask(id = "s1", title = "Viết DAO", isCompleted = true))
        )

        val taskEntity = task.toEntity(isSynced = true)
        val restoredTask = taskEntity.toDomain()
        assertEquals(task.id, restoredTask.id)
        assertEquals(task.title, restoredTask.title)
        assertEquals(task.note, restoredTask.note)
        assertEquals(task.subtasks, restoredTask.subtasks)
        assertTrue(taskEntity.isSynced)

        val lifeTaskEntity = task.copy(category = TaskCategory.CUOC_SONG).toEntity()
        assertEquals(TaskCategory.CUOC_SONG.id, lifeTaskEntity.toDomain().category.id)

        val categoryEntity = TaskCategory.CUOC_SONG.toEntity()
        val restoredCategory = categoryEntity.toDomain()
        assertEquals(TaskCategory.CUOC_SONG.id, restoredCategory.id)
        assertEquals(TaskCategory.CUOC_SONG.name, restoredCategory.name)

        val notif = NotificationItem(
            id = "n1",
            type = NotificationType.UPCOMING_DEADLINE,
            title = "Sắp đến hạn",
            message = "Còn 15 phút",
            timeText = "13:45",
            isUnread = true
        )
        assertEquals(notif, notif.toEntity().toDomain())

        val invalidTypeNotif = NotificationEntity(
            id = "n2",
            title = "Test",
            message = "Msg",
            type = "UNKNOWN_TYPE",
            timeText = "10:00",
            isUnread = false
        ).toDomain()
        assertEquals(NotificationType.REMINDER, invalidTypeNotif.type)
    }
}

