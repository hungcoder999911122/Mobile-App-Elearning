package com.example.bai02.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.bai02.data.local.AppSettings
import com.example.bai02.data.local.entity.TaskEntity
import java.util.concurrent.TimeUnit

/**
 * Interface điều phối lịch thông báo (giúp Unit Test ViewModel mà không phụ thuộc WorkManager).
 */
interface NotificationScheduler {
    fun scheduleTaskReminder(taskId: String, deadlineMillis: Long?, reminderTimeMillis: Long?)
    fun cancelTaskReminder(taskId: String)
    fun scheduleDailySummary()
    fun cancelDailySummary()
    fun syncAllSchedules(tasks: List<TaskEntity>, settings: AppSettings)
}

/**
 * Triển khai lập lịch thông báo nền bằng WorkManager.
 */
class WorkManagerNotificationScheduler(
    context: Context
) : NotificationScheduler {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    override fun scheduleTaskReminder(
        taskId: String,
        deadlineMillis: Long?,
        reminderTimeMillis: Long?
    ) {
        val now = System.currentTimeMillis()
        if (deadlineMillis == null || deadlineMillis <= now || reminderTimeMillis == null) {
            cancelTaskReminder(taskId)
            return
        }

        val delayMillis = (reminderTimeMillis - now).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<TaskReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(TaskReminderWorker.KEY_TASK_ID to taskId))
            .addTag(TAG_TASK_REMINDER)
            .build()

        workManager.enqueueUniqueWork(
            uniqueReminderName(taskId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun cancelTaskReminder(taskId: String) {
        workManager.cancelUniqueWork(uniqueReminderName(taskId))
    }

    override fun scheduleDailySummary() {
        val initialDelay = DeadlineCalculator.calculateNextDailySummaryDelayMillis()
        val request = PeriodicWorkRequestBuilder<DailySummaryWorker>(24L, TimeUnit.HOURS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .addTag(TAG_DAILY_SUMMARY)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_DAILY_SUMMARY_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    override fun cancelDailySummary() {
        workManager.cancelUniqueWork(UNIQUE_DAILY_SUMMARY_WORK)
    }

    override fun syncAllSchedules(tasks: List<TaskEntity>, settings: AppSettings) {
        if (settings.notifyReminder15m) {
            tasks.forEach { task ->
                if (task.isCompleted) {
                    cancelTaskReminder(task.id)
                } else {
                    scheduleTaskReminder(
                        taskId = task.id,
                        deadlineMillis = task.deadlineMillis,
                        reminderTimeMillis = task.reminderTimeMillis
                    )
                }
            }
        } else {
            workManager.cancelAllWorkByTag(TAG_TASK_REMINDER)
        }

        if (settings.notifyDailySummary) {
            scheduleDailySummary()
        } else {
            cancelDailySummary()
        }
    }

    companion object {
        private const val TAG_TASK_REMINDER = "uth_task_reminder"
        private const val TAG_DAILY_SUMMARY = "uth_daily_summary"
        private const val UNIQUE_DAILY_SUMMARY_WORK = "daily_summary_21h"

        fun uniqueReminderName(taskId: String): String = "task_reminder_$taskId"
    }
}

