package com.example.bai02.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.bai02.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// Tạo một instance DataStore riêng cho hồ sơ cá nhân và lịch sử hoạt động
private val Context.profileDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "uth_todo_profile"
)

/**
 * Interface trừu tượng cho việc lưu trữ hồ sơ người dùng và thống kê ngày.
 * Giúp tách biệt Android Context để viết Unit Test dễ dàng.
 */
interface UserProfileStorage {
    val profileFlow: Flow<UserProfile>
    val dailyCompletedCountsFlow: Flow<Map<String, Int>>
    val lastSyncTimeMillisFlow: Flow<Long?>

    suspend fun updateProfile(fullName: String, greetingName: String, email: String)
    suspend fun updateGoogleLink(isLinked: Boolean, email: String? = null, fullName: String? = null)
    suspend fun syncFromAuthProfile(profile: UserProfile) {}
    suspend fun recordTaskCompletion(dateKey: String, delta: Int)
    suspend fun updateLastSyncTime(timeMillis: Long = System.currentTimeMillis())
    suspend fun resetToGuest()
}

/**
 * Quản lý lưu trữ thông tin cá nhân động và số task hoàn thành theo từng ngày bằng DataStore.
 */
class UserProfileManager(context: Context) : UserProfileStorage {

    private val dataStore = context.applicationContext.profileDataStore

    override val profileFlow: Flow<UserProfile> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> mapPreferencesToProfile(prefs) }

    override val dailyCompletedCountsFlow: Flow<Map<String, Int>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> parseDailyCounts(prefs[KEY_DAILY_COMPLETED_COUNTS]) }

    override val lastSyncTimeMillisFlow: Flow<Long?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> prefs[KEY_LAST_SYNC_MILLIS] }

    override suspend fun updateProfile(fullName: String, greetingName: String, email: String) {
        val cleanName = fullName.trim().ifEmpty { DEFAULT_GUEST_NAME }
        val cleanGreeting = greetingName.trim().ifEmpty { "$cleanName!" }
        val cleanEmail = email.trim()

        dataStore.edit { prefs ->
            prefs[KEY_FULL_NAME] = cleanName
            prefs[KEY_GREETING_NAME] = cleanGreeting
            prefs[KEY_EMAIL] = cleanEmail
        }
    }

    override suspend fun updateGoogleLink(isLinked: Boolean, email: String?, fullName: String?) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_GOOGLE_LINKED] = isLinked
            if (!email.isNullOrBlank()) {
                prefs[KEY_EMAIL] = email.trim()
            }
            if (!fullName.isNullOrBlank()) {
                val cleanName = fullName.trim()
                prefs[KEY_FULL_NAME] = cleanName
                prefs[KEY_GREETING_NAME] = "$cleanName!"
            }
        }
    }

    override suspend fun syncFromAuthProfile(profile: UserProfile) {
        val cleanName = profile.fullName.trim().ifEmpty { DEFAULT_GUEST_NAME }
        val cleanGreeting = profile.greetingName.trim().ifEmpty { "$cleanName!" }
        val cleanEmail = profile.email.trim()
        val cleanId = profile.id.trim().ifEmpty {
            if (profile.isGoogleLinked) "google_user" else DEFAULT_GUEST_ID
        }

        dataStore.edit { prefs ->
            prefs[KEY_USER_ID] = cleanId
            prefs[KEY_FULL_NAME] = cleanName
            prefs[KEY_GREETING_NAME] = cleanGreeting
            prefs[KEY_EMAIL] = cleanEmail
            prefs[KEY_IS_GOOGLE_LINKED] = profile.isGoogleLinked
        }
    }

    override suspend fun recordTaskCompletion(dateKey: String, delta: Int) {
        if (dateKey.isBlank() || delta == 0) return
        dataStore.edit { prefs ->
            val currentMap = parseDailyCounts(prefs[KEY_DAILY_COMPLETED_COUNTS]).toMutableMap()
            val updatedCount = ((currentMap[dateKey] ?: 0) + delta).coerceAtLeast(0)
            if (updatedCount == 0) {
                currentMap.remove(dateKey)
            } else {
                currentMap[dateKey] = updatedCount
            }
            prefs[KEY_DAILY_COMPLETED_COUNTS] = serializeDailyCounts(currentMap)
        }
    }

    override suspend fun updateLastSyncTime(timeMillis: Long) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_SYNC_MILLIS] = timeMillis
        }
    }

    override suspend fun resetToGuest() {
        dataStore.edit { prefs ->
            prefs[KEY_USER_ID] = DEFAULT_GUEST_ID
            prefs[KEY_FULL_NAME] = DEFAULT_GUEST_NAME
            prefs[KEY_GREETING_NAME] = DEFAULT_GREETING_NAME
            prefs[KEY_EMAIL] = ""
            prefs[KEY_IS_GOOGLE_LINKED] = false
        }
    }

    companion object {
        const val DEFAULT_GUEST_ID = "guest_user"
        const val DEFAULT_GUEST_NAME = "Khách"
        const val DEFAULT_GREETING_NAME = "Khách!"

        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_FULL_NAME = stringPreferencesKey("full_name")
        private val KEY_GREETING_NAME = stringPreferencesKey("greeting_name")
        private val KEY_EMAIL = stringPreferencesKey("email")
        private val KEY_IS_GOOGLE_LINKED = booleanPreferencesKey("is_google_linked")
        private val KEY_LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        private val KEY_DAILY_COMPLETED_COUNTS = stringPreferencesKey("daily_completed_counts")

        internal fun mapPreferencesToProfile(prefs: Preferences): UserProfile {
            val fullName = prefs[KEY_FULL_NAME]?.takeIf { it.isNotBlank() } ?: DEFAULT_GUEST_NAME
            val greetingName = prefs[KEY_GREETING_NAME]?.takeIf { it.isNotBlank() } ?: "$fullName!"
            val email = prefs[KEY_EMAIL] ?: ""
            val isLinked = prefs[KEY_IS_GOOGLE_LINKED] ?: false
            val userId = prefs[KEY_USER_ID]?.takeIf { it.isNotBlank() }
                ?: if (isLinked) "google_user" else DEFAULT_GUEST_ID

            return UserProfile(
                id = userId,
                fullName = fullName,
                email = email,
                isGoogleLinked = isLinked,
                greetingName = greetingName
            )
        }

        internal fun parseDailyCounts(raw: String?): Map<String, Int> {
            if (raw.isNullOrBlank()) return emptyMap()
            val result = mutableMapOf<String, Int>()
            raw.split("|").forEach { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val date = parts[0].trim()
                    val count = parts[1].trim().toIntOrNull()
                    if (date.isNotEmpty() && count != null && count > 0) {
                        result[date] = count
                    }
                }
            }
            return result
        }

        internal fun serializeDailyCounts(counts: Map<String, Int>): String {
            return counts.entries
                .filter { it.key.isNotBlank() && it.value > 0 }
                .sortedBy { it.key }
                .joinToString("|") { "${it.key}:${it.value}" }
        }
    }
}

