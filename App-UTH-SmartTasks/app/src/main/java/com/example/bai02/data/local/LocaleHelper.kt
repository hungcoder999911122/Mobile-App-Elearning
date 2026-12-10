package com.example.bai02.data.local

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.bai02.data.model.AppLanguageRegistry

/**
 * Đồng bộ Locale của ứng dụng qua AppCompatDelegate (hoạt động cả API 24-32 và Android 13+).
 * Chỉ gọi setApplicationLocales khi ngôn ngữ thực sự khác để tránh recreate Activity vòng lặp.
 */
object LocaleHelper {
    fun applyLocale(languageCode: String) {
        val normalized = AppLanguageRegistry.normalizeCode(languageCode)
        val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        if (!currentTags.equals(normalized, ignoreCase = true)) {
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(normalized)
            )
        }
    }
}

