package com.example.bai02.data.repository

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings

/**
 * Lớp quản lý cấu hình từ xa Firebase Remote Config (OOP - Singleton/Manager Pattern)
 */
object RemoteConfigManager {

    private val remoteConfig: FirebaseRemoteConfig = Firebase.remoteConfig

    // Tên biến khóa cấu hình trên Firebase Console
    const val KEY_BANNER_MESSAGE = "banner_message"
    const val KEY_BANNER_MESSAGE_EN = "banner_message_en"

    fun init() {
        // 1. Cấu hình thời gian làm mới: Trong môi trường học tập/Debug, đặt = 0 giây
        // để khi bạn đổi trên web là app nhận được ngay lập tức (không bị cache)
        val configSettings = remoteConfigSettings {
            minimumFetchIntervalInSeconds = 0L
        }
        remoteConfig.setConfigSettingsAsync(configSettings)

        // 2. Thiết lập giá trị mặc định dưới máy (đề phòng khi mất mạng)
        val defaultValues = mapOf(
            KEY_BANNER_MESSAGE to "Bắt đầu từ việc nhỏ nhất nhé.",
            KEY_BANNER_MESSAGE_EN to ""
        )
        remoteConfig.setDefaultsAsync(defaultValues)

        // 3. Kéo dữ liệu mới nhất từ máy chủ Firebase về và kích hoạt
        fetchLatestConfig()
    }

    fun fetchLatestConfig(onComplete: (() -> Unit)? = null) {
        remoteConfig.fetchAndActivate().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Log.d("REMOTE_CONFIG", "Lấy cấu hình thành công: ${getBannerMessage()}")
            } else {
                Log.e("REMOTE_CONFIG", "Lỗi lấy cấu hình từ xa")
            }
            onComplete?.invoke()
        }
    }

    /**
     * Lấy câu thông điệp mới nhất từ Firebase về hiển thị theo ngôn ngữ hiện tại.
     */
    fun getBannerMessage(languageCode: String = "vi"): String {
        val viMessage = remoteConfig.getString(KEY_BANNER_MESSAGE)
            .ifBlank { "Bắt đầu từ việc nhỏ nhất nhé." }
        if (languageCode.trim().lowercase() == "en") {
            val enRemote = remoteConfig.getString(KEY_BANNER_MESSAGE_EN).trim()
            if (enRemote.isNotEmpty()) return enRemote
            return if (viMessage.contains("Mùa thi", ignoreCase = true) ||
                viMessage.contains("SV UTH", ignoreCase = true)
            ) {
                "Exam season is here, UTH students keep going!"
            } else {
                "Start with the smallest task today."
            }
        }
        return viMessage
    }
}