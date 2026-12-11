package com.example.bai02.worker

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.bai02.MainActivity
import com.example.bai02.R

enum class NotificationPermissionState {
    GRANTED,
    NOT_GRANTED,
    BLOCKED
}

/**
 * Quản lý NotificationChannel (có âm thanh / im lặng) và hiển thị thông báo an toàn theo quyền Android 13+.
 */
object TaskNotificationHelper {

    const val CHANNEL_ID_SOUND = "uth_todo_reminders_sound"
    const val CHANNEL_ID_SILENT = "uth_todo_reminders_silent"
    const val EXTRA_TASK_ID = "extra_notification_task_id"

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val soundChannel = NotificationChannel(
            CHANNEL_ID_SOUND,
            "Nhắc nhở công việc (Có âm thanh)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Thông báo nhắc việc trước hạn chót và tổng kết hằng ngày"
        }

        val silentChannel = NotificationChannel(
            CHANNEL_ID_SILENT,
            "Nhắc nhở công việc (Im lặng)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Thông báo nhắc việc không phát âm thanh"
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannel(soundChannel)
        manager.createNotificationChannel(silentChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun areNotificationsEnabled(context: Context): Boolean {
        return hasNotificationPermission(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun resolvePermissionState(
        context: Context,
        wasAskedBefore: Boolean,
        shouldShowRationale: Boolean
    ): NotificationPermissionState {
        val granted = hasNotificationPermission(context)
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        return when {
            granted && systemEnabled -> NotificationPermissionState.GRANTED
            granted && !systemEnabled -> NotificationPermissionState.BLOCKED
            wasAskedBefore && !shouldShowRationale -> NotificationPermissionState.BLOCKED
            else -> NotificationPermissionState.NOT_GRANTED
        }
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    @SuppressLint("MissingPermission")
    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        soundEnabled: Boolean,
        taskId: String? = null
    ) {
        ensureChannels(context)
        if (!areNotificationsEnabled(context)) {
            return
        }

        val channelId = if (soundEnabled) CHANNEL_ID_SOUND else CHANNEL_ID_SILENT
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!taskId.isNullOrBlank()) {
                putExtra(EXTRA_TASK_ID, taskId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_logo_uth1)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(
                if (soundEnabled) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )

        if (!soundEnabled) {
            builder.setSilent(true)
        }

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }
}

