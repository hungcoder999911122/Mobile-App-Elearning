package com.example.bai02.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.bai02.data.local.AppDatabase
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.entity.NotificationEntity
import com.example.bai02.data.model.NotificationType
import kotlinx.coroutines.flow.first

/**
 * Worker gửi thông báo tổng kết công việc hằng ngày lúc 21:00 từ dữ liệu thật trong Room.
 */
class DailySummaryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsManager(applicationContext).getInitialSettings()
        if (!settings.notifyDailySummary) {
            return Result.success()
        }

        val db = AppDatabase.getInstance(applicationContext)
        val tasks = db.taskDao().observeAllTasks().first()
        val completedCount = tasks.count { it.isCompleted }
        val pendingCount = tasks.count { !it.isCompleted }

        val title = "Tổng kết cuối ngày"
        val message = "Bạn đã hoàn thành $completedCount việc, còn $pendingCount việc đang chờ."

        TaskNotificationHelper.showNotification(
            context = applicationContext,
            notificationId = DAILY_SUMMARY_NOTIFICATION_ID,
            title = title,
            message = message,
            soundEnabled = settings.notifySound
        )

        db.notificationDao().upsertNotification(
            NotificationEntity(
                id = "daily_summary_${System.currentTimeMillis()}",
                type = NotificationType.GREAT_JOB.name,
                title = title,
                message = message,
                timeText = "21:00",
                isUnread = true
            )
        )

        return Result.success()
    }

    companion object {
        const val DAILY_SUMMARY_NOTIFICATION_ID = 2100
    }
}

