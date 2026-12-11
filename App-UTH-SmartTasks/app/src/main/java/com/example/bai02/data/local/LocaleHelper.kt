package com.example.bai02.data.local

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import com.example.bai02.data.model.AppLanguageRegistry
import java.util.Locale

/**
 * Hỗ trợ tạo Context theo ngôn ngữ đã chọn để Compose recompose tức thì,
 * không cần recreate Activity (tránh giật trắng màn hình khi đổi ngôn ngữ).
 */
object LocaleHelper {
    fun createLocalizedContext(base: Context, languageCode: String): Context {
        val normalized = AppLanguageRegistry.normalizeCode(languageCode)
        val locale = Locale.forLanguageTag(normalized)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        val localizedConfigContext = base.createConfigurationContext(config)
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localizedConfigContext.resources
        }
    }

    fun applyLocale(languageCode: String) {
        val normalized = AppLanguageRegistry.normalizeCode(languageCode)
        Locale.setDefault(Locale.forLanguageTag(normalized))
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
