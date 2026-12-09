package com.example.bai02.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

// Chỉ tạo một instance DataStore duy nhất cho toàn ứng dụng
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "uth_todo_settings"
)

/**
 * Chế độ giao diện ứng dụng hỗ trợ.
 */
enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM;

    companion object {
        fun fromValue(value: String?): ThemeMode {
            val normalized = value?.trim()?.uppercase()
            return entries.firstOrNull { it.name == normalized } ?: SYSTEM
        }
    }
}

/**
 * Dữ liệu cấu hình tổng hợp của người dùng.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColorHex: String = SettingsManager.DEFAULT_ACCENT_COLOR,
    val languageCode: String = SettingsManager.DEFAULT_LANGUAGE,
    val notifyReminder15m: Boolean = true,
    val notifySound: Boolean = true,
    val notifyDailySummary: Boolean = false
)

/**
 * Interface giúp tách biệt tầng lưu trữ cấu hình, thuận tiện cho việc Unit Test.
 */
interface SettingsStorage {
    val settingsFlow: Flow<AppSettings>
    suspend fun getInitialSettings(): AppSettings
    suspend fun updateThemeMode(mode: ThemeMode)
    suspend fun updateAccentColor(hexColor: String)
    suspend fun updateLanguage(languageCode: String)
    suspend fun updateReminder15m(enabled: Boolean)
    suspend fun updateNotificationSound(enabled: Boolean)
    suspend fun updateDailySummary(enabled: Boolean)
}

/**
 * Quản lý lưu trữ Key-Value bằng Preferences DataStore.
 */
class SettingsManager(context: Context) : SettingsStorage {

    private val dataStore = context.applicationContext.settingsDataStore

    override val settingsFlow: Flow<AppSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> mapPreferencesToSettings(prefs) }

    /**
     * Đọc cấu hình ban đầu (bất đồng bộ) để màn hình khởi động nạp Theme trước khi vẽ UI.
     */
    override suspend fun getInitialSettings(): AppSettings = settingsFlow.first()

    override suspend fun updateThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs -> prefs[KEY_THEME_MODE] = mode.name }
    }

    override suspend fun updateAccentColor(hexColor: String) {
        val validHex = normalizeAccentColor(hexColor)
        dataStore.edit { prefs -> prefs[KEY_ACCENT_COLOR] = validHex }
    }

    override suspend fun updateLanguage(languageCode: String) {
        val validLang = normalizeLanguageCode(languageCode)
        dataStore.edit { prefs -> prefs[KEY_LANGUAGE_CODE] = validLang }
    }

    override suspend fun updateReminder15m(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_NOTIFY_REMINDER_15M] = enabled }
    }

    override suspend fun updateNotificationSound(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_NOTIFY_SOUND] = enabled }
    }

    override suspend fun updateDailySummary(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_NOTIFY_DAILY_SUMMARY] = enabled }
    }

    companion object {
        const val DEFAULT_ACCENT_COLOR = "#2196F3"
        const val DEFAULT_LANGUAGE = "vi"

        val SUPPORTED_ACCENT_COLORS = listOf(
            "#2196F3", // Xanh dương
            "#4CAF50", // Xanh lá
            "#FF7043", // Cam
            "#9C27B0"  // Tím
        )

        val SUPPORTED_LANGUAGES = listOf("vi", "en")

        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
        private val KEY_LANGUAGE_CODE = stringPreferencesKey("language_code")
        private val KEY_NOTIFY_REMINDER_15M = booleanPreferencesKey("notify_reminder_15m")
        private val KEY_NOTIFY_SOUND = booleanPreferencesKey("notify_sound")
        private val KEY_NOTIFY_DAILY_SUMMARY = booleanPreferencesKey("notify_daily_summary")

        internal fun normalizeAccentColor(hex: String?): String {
            val normalized = hex?.trim()?.uppercase()
            return if (normalized != null && SUPPORTED_ACCENT_COLORS.contains(normalized)) {
                normalized
            } else {
                DEFAULT_ACCENT_COLOR
            }
        }

        internal fun normalizeLanguageCode(code: String?): String {
            val normalized = code?.trim()?.lowercase()
            return if (normalized != null && SUPPORTED_LANGUAGES.contains(normalized)) {
                normalized
            } else {
                DEFAULT_LANGUAGE
            }
        }

        internal fun mapPreferencesToSettings(prefs: Preferences): AppSettings = AppSettings(
            themeMode = ThemeMode.fromValue(prefs[KEY_THEME_MODE]),
            accentColorHex = normalizeAccentColor(prefs[KEY_ACCENT_COLOR]),
            languageCode = normalizeLanguageCode(prefs[KEY_LANGUAGE_CODE]),
            notifyReminder15m = prefs[KEY_NOTIFY_REMINDER_15M] ?: true,
            notifySound = prefs[KEY_NOTIFY_SOUND] ?: true,
            notifyDailySummary = prefs[KEY_NOTIFY_DAILY_SUMMARY] ?: false
        )
    }
}

