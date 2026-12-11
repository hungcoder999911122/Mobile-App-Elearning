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
    fun scheduleTaskReminder(
        taskId: String,
        deadlineMillis: Long?,
        reminderTimeMillis: Long?,
        taskTitle: String = "",
        taskTime: String = "",
        ownerId: String = "",
        isGuest: Boolean = false
    )
    fun scheduleOverdueCheck(
        taskId: String,
        deadlineMillis: Long?,
        taskTitle: String = "",
        taskTime: String = "",
        ownerId: String = "",
        isGuest: Boolean = false
    ) {}
    fun cancelTaskReminder(taskId: String)
    fun cancelOverdueCheck(taskId: String) {}
    fun cancelAllGuestReminders() {}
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
        reminderTimeMillis: Long?,
        taskTitle: String,
        taskTime: String,
        ownerId: String,
        isGuest: Boolean
    ) {
        val now = System.currentTimeMillis()
        if (deadlineMillis == null || deadlineMillis <= now || reminderTimeMillis == null) {
            cancelTaskReminder(taskId)
            return
        }

        val delayMillis = (reminderTimeMillis - now).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<TaskReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    TaskReminderWorker.KEY_TASK_ID to taskId,
                    TaskReminderWorker.KEY_TASK_TITLE to taskTitle,
                    TaskReminderWorker.KEY_TASK_TIME to taskTime,
                    TaskReminderWorker.KEY_OWNER_ID to ownerId,
                    TaskReminderWorker.KEY_IS_GUEST to isGuest,
                    TaskReminderWorker.KEY_DEADLINE_MILLIS to deadlineMillis
                )
            )
            .addTag(TAG_TASK_REMINDER)
            .apply { if (isGuest) addTag(TAG_GUEST_WORK) }
            .build()

        workManager.enqueueUniqueWork(
            uniqueReminderName(taskId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun scheduleOverdueCheck(
        taskId: String,
        deadlineMillis: Long?,
        taskTitle: String,
        taskTime: String,
        ownerId: String,
        isGuest: Boolean
    ) {
        if (deadlineMillis == null) {
            cancelOverdueCheck(taskId)
            return
        }
        val now = System.currentTimeMillis()
        val delayMillis = (deadlineMillis - now + 60_000L).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<OverdueCheckWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    OverdueCheckWorker.KEY_TASK_ID to taskId,
                    OverdueCheckWorker.KEY_TASK_TITLE to taskTitle,
                    OverdueCheckWorker.KEY_TASK_TIME to taskTime,
                    OverdueCheckWorker.KEY_OWNER_ID to ownerId,
                    OverdueCheckWorker.KEY_IS_GUEST to isGuest,
                    OverdueCheckWorker.KEY_DEADLINE_MILLIS to deadlineMillis
                )
            )
            .addTag(TAG_TASK_OVERDUE)
            .apply { if (isGuest) addTag(TAG_GUEST_WORK) }
            .build()

        workManager.enqueueUniqueWork(
            uniqueOverdueName(taskId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun cancelTaskReminder(taskId: String) {
        workManager.cancelUniqueWork(uniqueReminderName(taskId))
        cancelOverdueCheck(taskId)
    }

    override fun cancelOverdueCheck(taskId: String) {
        workManager.cancelUniqueWork(uniqueOverdueName(taskId))
    }

    override fun cancelAllGuestReminders() {
        workManager.cancelAllWorkByTag(TAG_GUEST_WORK)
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
        if (settings.notifyUpcoming && settings.notifyReminder15m) {
            tasks.forEach { task ->
                if (task.isCompleted || task.isDeleted || task.reminderOffsetMinutes < 0) {
                    workManager.cancelUniqueWork(uniqueReminderName(task.id))
                } else {
                    val reminderMillis = DeadlineCalculator.calculateReminderTimeMillis(
                        task.deadlineMillis,
                        task.reminderOffsetMinutes
                    ) ?: task.reminderTimeMillis
                    scheduleTaskReminder(
                        taskId = task.id,
                        deadlineMillis = task.deadlineMillis,
                        reminderTimeMillis = reminderMillis,
                        taskTitle = task.title,
                        taskTime = task.time,
                        ownerId = task.ownerId,
                        isGuest = false
                    )
                }
            }
        } else {
            workManager.cancelAllWorkByTag(TAG_TASK_REMINDER)
        }

        if (settings.notifyOverdue) {
            tasks.forEach { task ->
                if (task.isCompleted || task.isDeleted) {
                    cancelOverdueCheck(task.id)
                } else {
                    scheduleOverdueCheck(
                        taskId = task.id,
                        deadlineMillis = task.deadlineMillis,
                        taskTitle = task.title,
                        taskTime = task.time,
                        ownerId = task.ownerId,
                        isGuest = false
                    )
                }
            }
        } else {
            workManager.cancelAllWorkByTag(TAG_TASK_OVERDUE)
        }

        if (settings.notifyDailySummary) {
            scheduleDailySummary()
        } else {
            cancelDailySummary()
        }
    }

    companion object {
        private const val TAG_TASK_REMINDER = "uth_task_reminder"
        private const val TAG_TASK_OVERDUE = "uth_task_overdue"
        private const val TAG_DAILY_SUMMARY = "uth_daily_summary"
        private const val TAG_GUEST_WORK = "uth_guest_work"
        private const val UNIQUE_DAILY_SUMMARY_WORK = "daily_summary_21h"

        fun uniqueReminderName(taskId: String): String = "task_reminder_$taskId"
        fun uniqueOverdueName(taskId: String): String = "task_overdue_$taskId"
    }
}

