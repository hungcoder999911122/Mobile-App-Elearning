package com.example.bai02.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.bai02.R
import com.example.bai02.data.local.AppDatabase
import com.example.bai02.data.local.LocaleHelper
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.entity.NotificationEntity
import com.example.bai02.data.model.NotificationType
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Worker gửi thông báo nhắc việc theo offset của từng Task và lưu lịch sử vào Room.
 */
class TaskReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.success()
        val isGuest = inputData.getBoolean(KEY_IS_GUEST, false)
        val inputOwnerId = inputData.getString(KEY_OWNER_ID).orEmpty()
        val fallbackTitle = inputData.getString(KEY_TASK_TITLE).orEmpty()
        val fallbackTime = inputData.getString(KEY_TASK_TIME).orEmpty()
        val deadlineMillis = inputData.getLong(KEY_DEADLINE_MILLIS, 0L)

        val settings = SettingsManager(applicationContext).getInitialSettings()
        if (!settings.notifyUpcoming && !settings.notifyReminder15m) {
            return Result.success()
        }

        val db = AppDatabase.getInstance(applicationContext)
        val resolvedTitle: String
        val resolvedTime: String
        val resolvedOwnerId: String
        val isCustomOffset: Boolean

        if (isGuest) {
            if (fallbackTitle.isBlank()) return Result.success()
            resolvedTitle = fallbackTitle
            resolvedTime = fallbackTime
            resolvedOwnerId = "guest"
            isCustomOffset = false
        } else {
            val task = db.taskDao().observeTaskById(taskId).first()
                ?: return Result.success()
            if (task.isCompleted || task.isDeleted || task.reminderOffsetMinutes < 0) {
                return Result.success()
            }
            resolvedTitle = task.title
            resolvedTime = task.time
            resolvedOwnerId = task.ownerId.ifBlank { inputOwnerId }
            isCustomOffset = task.reminderOffsetMinutes != 15
        }

        val eventKey = "upcoming_${taskId}_${deadlineMillis}"
        if (db.notificationDao().findByEventKey(eventKey) != null) {
            return Result.success()
        }

        val localizedContext = LocaleHelper.createLocalizedContext(applicationContext, settings.languageCode)
        val title = localizedContext.getString(
            if (isCustomOffset) R.string.notifications_reminder_title else R.string.notifications_upcoming_title
        )
        val message = localizedContext.getString(
            if (isCustomOffset) R.string.notifications_reminder_message else R.string.notifications_upcoming_message,
            resolvedTitle,
            resolvedTime
        )

        TaskNotificationHelper.showNotification(
            context = applicationContext,
            notificationId = taskId.hashCode(),
            title = title,
            message = message,
            soundEnabled = settings.notifySound,
            taskId = taskId
        )

        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        db.notificationDao().upsertNotification(
            NotificationEntity(
                id = "reminder_${taskId}_${System.currentTimeMillis()}",
                type = if (isCustomOffset) NotificationType.REMINDER.name else NotificationType.UPCOMING_DEADLINE.name,
                title = title,
                message = message,
                timeText = timeText,
                isUnread = true,
                relatedTaskId = taskId,
                ownerId = resolvedOwnerId,
                eventKey = eventKey
            )
        )

        return Result.success()
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
        const val KEY_TASK_TITLE = "task_title"
        const val KEY_TASK_TIME = "task_time"
        const val KEY_OWNER_ID = "owner_id"
        const val KEY_IS_GUEST = "is_guest"
        const val KEY_DEADLINE_MILLIS = "deadline_millis"
    }
}

