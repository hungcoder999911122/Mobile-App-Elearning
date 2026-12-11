package com.example.bai02

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.bai02.data.local.AppDatabase
import com.example.bai02.data.local.AppSettings
import com.example.bai02.data.local.LocaleHelper
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.UserProfileManager
import com.example.bai02.data.repository.OfflineFirstTaskRepository
import com.example.bai02.data.repository.RoomNotificationRepository
import com.example.bai02.navigation.AppNavigation
import com.example.bai02.ui.theme.Bai01Theme
import com.example.bai02.worker.WorkManagerNotificationScheduler
import kotlinx.coroutines.flow.first
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : AppCompatActivity() {

    // 1. Khai báo biến quản lý Firebase Analytics
    private lateinit var analytics: FirebaseAnalytics

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 2. Khởi tạo Firebase Analytics
        analytics = Firebase.analytics

        // 3. Ghi lại sự kiện khởi động ứng dụng đầu tiên để kiểm tra
        analytics.logEvent(FirebaseAnalytics.Event.APP_OPEN) {
            param("screen_source", "main_activity_created")
        }

        // 4. XIN QUYỀN GỬI THÔNG BÁO TỪ NGƯỜI DÙNG (FCM)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }

        // 5. LẤY MÃ "FCM TOKEN" ĐỂ PHỤC VỤ VIỆC TEST GỬI THÔNG BÁO
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val fcmToken = task.result
                Log.d("FCM_DEBUG", "==================================================")
                Log.d("FCM_DEBUG", "MÃ TOKEN FCM CỦA BẠN LÀ:")
                Log.d("FCM_DEBUG", fcmToken)
                Log.d("FCM_DEBUG", "==================================================")
            } else {
                Log.e("FCM_DEBUG", "Lỗi không lấy được Token FCM: ${task.exception?.message}")
            }
        }

        // Khởi động dịch vụ Firebase Remote Config
        com.example.bai02.data.repository.RemoteConfigManager.init()

        // 6. Chạy giao diện Compose: đọc cấu hình DataStore trước khi hiển thị UI chính
        setContent {
            val settingsManager = remember(applicationContext) {
                SettingsManager(applicationContext)
            }
            val profileManager = remember(applicationContext) {
                UserProfileManager(applicationContext)
            }
            val database = remember(applicationContext) {
                AppDatabase.getInstance(applicationContext)
            }
            val taskRepository = remember(database) {
                OfflineFirstTaskRepository(
                    taskDao = database.taskDao(),
                    categoryDao = database.categoryDao()
                )
            }
            val notificationRepository = remember(database) {
                RoomNotificationRepository(database.notificationDao())
            }
            val notificationScheduler = remember(applicationContext) {
                WorkManagerNotificationScheduler(applicationContext)
            }
            val syncNotificationSchedules: suspend () -> Unit = remember(
                database,
                settingsManager,
                notificationScheduler
            ) {
                {
                    val tasks = database.taskDao().observeAllTasks().first()
                    val latestSettings = settingsManager.getInitialSettings()
                    notificationScheduler.syncAllSchedules(tasks, latestSettings)
                }
            }
            val initialSettings by produceState<AppSettings?>(initialValue = null, settingsManager) {
                value = settingsManager.getInitialSettings()
            }

            val loadedInitial = initialSettings
            if (loadedInitial != null) {
                val appSettings by settingsManager.settingsFlow.collectAsState(initial = loadedInitial)

                LaunchedEffect(appSettings.languageCode) {
                    LocaleHelper.applyLocale(appSettings.languageCode)
                }

                LaunchedEffect(Unit) {
                    syncNotificationSchedules()
                }

                Bai01Theme(
                    themeMode = appSettings.themeMode,
                    accentColorHex = appSettings.accentColorHex
                ) {
                    AppNavigation(
                        settingsManager = settingsManager,
                        profileStorage = profileManager,
                        taskRepository = taskRepository,
                        notificationRepository = notificationRepository,
                        notificationScheduler = notificationScheduler,
                        onSyncNotificationSchedules = syncNotificationSchedules
                    )
                }
            }
        }
    }
}
