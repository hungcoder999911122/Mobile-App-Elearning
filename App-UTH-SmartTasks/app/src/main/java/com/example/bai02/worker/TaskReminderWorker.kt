package com.example.bai02.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.bai02.data.local.AppDatabase
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.entity.NotificationEntity
import com.example.bai02.data.model.NotificationType
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Worker gửi thông báo nhắc việc trước hạn chót 15 phút và lưu lịch sử vào Room.
 */
class TaskReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.success()

        val settings = SettingsManager(applicationContext).getInitialSettings()
        if (!settings.notifyReminder15m) {
            return Result.success()
        }

        val db = AppDatabase.getInstance(applicationContext)
        val task = db.taskDao().observeTaskById(taskId).first()
            ?: return Result.success()

        if (task.isCompleted) {
            return Result.success()
        }

        val title = "Sắp đến hạn"
        val message = "${task.title} lúc ${task.time}."

        TaskNotificationHelper.showNotification(
            context = applicationContext,
            notificationId = taskId.hashCode(),
            title = title,
            message = message,
            soundEnabled = settings.notifySound
        )

        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        db.notificationDao().upsertNotification(
            NotificationEntity(
                id = "reminder_${task.id}_${System.currentTimeMillis()}",
                type = NotificationType.UPCOMING_DEADLINE.name,
                title = title,
                message = message,
                timeText = timeText,
                isUnread = true
            )
        )

        return Result.success()
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
    }
}

