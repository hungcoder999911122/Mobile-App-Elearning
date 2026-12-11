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
 * Worker kiểm tra quá hạn một lần cho mỗi mốc deadline của Task (chống spam bằng eventKey).
 */
class OverdueCheckWorker(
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
        if (!settings.notifyOverdue) {
            return Result.success()
        }

        val db = AppDatabase.getInstance(applicationContext)
        val resolvedTitle: String
        val resolvedTime: String
        val resolvedOwnerId: String

        if (isGuest) {
            if (fallbackTitle.isBlank()) return Result.success()
            resolvedTitle = fallbackTitle
            resolvedTime = fallbackTime
            resolvedOwnerId = "guest"
        } else {
            val task = db.taskDao().observeTaskById(taskId).first()
                ?: return Result.success()
            if (task.isCompleted || task.isDeleted) {
                return Result.success()
            }
            val effectiveDeadline = task.deadlineMillis ?: deadlineMillis
            if (effectiveDeadline > System.currentTimeMillis()) {
                return Result.success()
            }
            resolvedTitle = task.title
            resolvedTime = task.time
            resolvedOwnerId = task.ownerId.ifBlank { inputOwnerId }
        }

        val eventKey = "overdue_${taskId}_${deadlineMillis}"
        if (db.notificationDao().findByEventKey(eventKey) != null) {
            return Result.success()
        }

        val localizedContext = LocaleHelper.createLocalizedContext(applicationContext, settings.languageCode)
        val title = localizedContext.getString(R.string.notifications_overdue_title)
        val message = localizedContext.getString(
            R.string.notifications_overdue_message,
            resolvedTitle,
            resolvedTime
        )

        TaskNotificationHelper.showNotification(
            context = applicationContext,
            notificationId = ("overdue_$taskId").hashCode(),
            title = title,
            message = message,
            soundEnabled = settings.notifySound,
            taskId = taskId
        )

        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        db.notificationDao().upsertNotification(
            NotificationEntity(
                id = "overdue_${taskId}_${System.currentTimeMillis()}",
                type = NotificationType.OVERDUE.name,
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

