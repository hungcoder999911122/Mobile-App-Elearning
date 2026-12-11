package com.example.bai02.data.local

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.bai02.data.model.AppLanguageRegistry
import java.util.Locale

/**
 * Đồng bộ Locale của ứng dụng qua AppCompatDelegate và tạo ConfigurationContext cho Compose
 * để chuyển ngôn ngữ tức thì không gây chớp nháy Activity.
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

    fun createLocalizedContext(baseContext: Context, languageCode: String): Pair<Context, Configuration> {
        val normalized = AppLanguageRegistry.normalizeCode(languageCode)
        val locale = Locale.forLanguageTag(normalized)
        Locale.setDefault(locale)
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        val localizedContext = baseContext.createConfigurationContext(config)
        return localizedContext to config
    }
}
