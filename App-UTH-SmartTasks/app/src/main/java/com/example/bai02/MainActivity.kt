package com.example.bai02

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.bai02.data.local.AppSettings
import com.example.bai02.data.local.LocaleHelper
import com.example.bai02.navigation.AppNavigation
import com.example.bai02.ui.theme.Bai01Theme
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

        val appContainer = (application as UthTodoApplication).appContainer

        // 6. Chạy giao diện Compose: đọc cấu hình DataStore trước khi hiển thị UI chính
        setContent {
            val settingsManager = appContainer.settingsManager
            val initialSettings by produceState<AppSettings?>(initialValue = null, settingsManager) {
                value = settingsManager.getInitialSettings()
            }

            val loadedInitial = initialSettings
            if (loadedInitial != null) {
                val appSettings by settingsManager.settingsFlow.collectAsState(initial = loadedInitial)
                val baseContext = LocalContext.current
                val (localizedContext, localizedConfig) = remember(appSettings.languageCode, baseContext) {
                    LocaleHelper.createLocalizedContext(baseContext, appSettings.languageCode)
                }

                LaunchedEffect(appSettings.languageCode) {
                    LocaleHelper.applyLocale(appSettings.languageCode)
                }

                val baseContext = LocalContext.current
                val localizedContext = remember(baseContext, appSettings.languageCode) {
                    LocaleHelper.createLocalizedContext(baseContext, appSettings.languageCode)
                }

                CompositionLocalProvider(
                    LocalContext provides localizedContext,
                    LocalConfiguration provides localizedContext.resources.configuration
                ) {
                    Bai01Theme(
                        themeMode = appSettings.themeMode,
                        accentColorHex = appSettings.accentColorHex
                    ) {
                        AppNavigation(appContainer = appContainer)
                    }
                }
            }
        }
    }
}
