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
import com.example.bai02.data.model.WeeklyActivity
import com.google.firebase.auth.FirebaseAuth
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

        val currentUser = FirebaseAuth.getInstance().currentUser
            ?.takeIf { !it.isAnonymous }
            ?: return Result.success()
        val ownerId = currentUser.uid

        val db = AppDatabase.getInstance(applicationContext)
        val todayKey = WeeklyActivity.todayDateKey()
        val eventKey = "daily_summary_${todayKey}_${ownerId}"
        if (db.notificationDao().findByEventKey(eventKey) != null) {
            return Result.success()
        }

        val tasks = db.taskDao().observeTasksByOwner(ownerId).first().filterNot { it.isDeleted }
        val completedCount = tasks.count { it.isCompleted }
        val pendingCount = tasks.count { !it.isCompleted }

        val localizedContext = LocaleHelper.createLocalizedContext(applicationContext, settings.languageCode)
        val title = localizedContext.getString(R.string.notifications_daily_summary_title)
        val message = localizedContext.getString(
            R.string.notifications_daily_summary_message,
            completedCount,
            pendingCount
        )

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
                isUnread = true,
                ownerId = ownerId,
                eventKey = eventKey
            )
        )

        return Result.success()
    }

    companion object {
        const val DAILY_SUMMARY_NOTIFICATION_ID = 2100
    }
}

