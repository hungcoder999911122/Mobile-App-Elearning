package com.example.bai02.data.model

import androidx.annotation.StringRes
import com.example.bai02.R
import com.example.bai02.data.local.AppSettings
import com.example.bai02.data.local.SettingsManager

/**
 * Đại diện cho một ngôn ngữ được ứng dụng hỗ trợ (OOP - Value Object).
 * Sử dụng nativeName để người dùng luôn nhận ra ngôn ngữ của mình bất kể đang ở Locale nào.
 */
data class AppLanguage(
    val code: String,
    val nativeName: String,
    @StringRes val labelResId: Int
)

/**
 * Registry tập trung quản lý danh sách Locale được hỗ trợ.
 * Khi cần mở rộng ngôn ngữ mới (ja, ko, zh-CN, fr, es...), chỉ cần:
 * 1. Thêm thư mục res/values-<locale>/strings.xml
 * 2. Đăng ký thêm một mục vào [supportedLanguages]
 * 3. Khai báo thêm trong res/xml/locales_config.xml
 */
object AppLanguageRegistry {
    const val DEFAULT_LANGUAGE_CODE = "vi"

    val supportedLanguages: List<AppLanguage> = listOf(
        AppLanguage(code = "vi", nativeName = "Tiếng Việt", labelResId = R.string.language_vietnamese),
        AppLanguage(code = "en", nativeName = "English", labelResId = R.string.language_english)
    )

    val supportedCodes: List<String>
        get() = supportedLanguages.map { it.code }

    fun normalizeCode(code: String?): String {
        val trimmed = code?.trim()
        if (trimmed.isNullOrEmpty()) return DEFAULT_LANGUAGE_CODE
        val matched = supportedLanguages.firstOrNull {
            it.code.equals(trimmed, ignoreCase = true)
        }
        return matched?.code ?: DEFAULT_LANGUAGE_CODE
    }

    fun findByCode(code: String?): AppLanguage {
        val normalized = normalizeCode(code)
        return supportedLanguages.firstOrNull { it.code == normalized }
            ?: supportedLanguages.first()
    }
}

/**
 * Tùy chọn màu chủ đạo (Accent Color) cho giao diện.
 */
data class AccentColorOption(
    val hex: String,
    val colorValue: Long,
    @StringRes val labelResId: Int
)

object AccentColorPalette {
    val options: List<AccentColorOption> = listOf(
        AccentColorOption(
            hex = "#2196F3",
            colorValue = 0xFF2196F3,
            labelResId = R.string.settings_accent_blue
        ),
        AccentColorOption(
            hex = "#4CAF50",
            colorValue = 0xFF4CAF50,
            labelResId = R.string.settings_accent_green
        ),
        AccentColorOption(
            hex = "#FF7043",
            colorValue = 0xFFFF7043,
            labelResId = R.string.settings_accent_orange
        ),
        AccentColorOption(
            hex = "#9C27B0",
            colorValue = 0xFF9C27B0,
            labelResId = R.string.settings_accent_purple
        )
    )
}

/**
 * Trạng thái giao diện cho SettingsScreen (State Holder Pattern).
 */
data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val userInitials: String = "K",
    val isLoading: Boolean = true,
    val isLanguageSheetVisible: Boolean = false
) {
    val currentLanguage: AppLanguage
        get() = AppLanguageRegistry.findByCode(settings.languageCode)

    val normalizedAccentHex: String
        get() = SettingsManager.normalizeAccentColor(settings.accentColorHex)
}

