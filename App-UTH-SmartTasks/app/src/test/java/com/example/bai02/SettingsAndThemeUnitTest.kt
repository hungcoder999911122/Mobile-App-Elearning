package com.example.bai02

import com.example.bai02.data.local.AppSettings
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.local.ThemeMode
import com.example.bai02.data.model.AppLanguageRegistry
import com.example.bai02.data.model.SettingsUiState
import com.example.bai02.ui.theme.AccentBlue
import com.example.bai02.ui.theme.AccentGreen
import com.example.bai02.ui.theme.AccentOrange
import com.example.bai02.ui.theme.AccentPurple
import com.example.bai02.ui.theme.DarkBackground
import com.example.bai02.ui.theme.LightBackground
import com.example.bai02.ui.theme.resolveColorScheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeSettingsStorage(
    initial: AppSettings = AppSettings()
) : SettingsStorage {
    private val state = MutableStateFlow(initial)
    override val settingsFlow: Flow<AppSettings> = state

    override suspend fun getInitialSettings(): AppSettings = state.first()

    override suspend fun updateThemeMode(mode: ThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }

    override suspend fun updateAccentColor(hexColor: String) {
        state.value = state.value.copy(accentColorHex = SettingsManager.normalizeAccentColor(hexColor))
    }

    override suspend fun updateLanguage(languageCode: String) {
        state.value = state.value.copy(languageCode = AppLanguageRegistry.normalizeCode(languageCode))
    }

    override suspend fun updateReminder15m(enabled: Boolean) {
        state.value = state.value.copy(notifyReminder15m = enabled)
    }

    override suspend fun updateNotificationSound(enabled: Boolean) {
        state.value = state.value.copy(notifySound = enabled)
    }

    override suspend fun updateDailySummary(enabled: Boolean) {
        state.value = state.value.copy(notifyDailySummary = enabled)
    }
}

class SettingsAndThemeUnitTest {

    @Test
    fun languageRegistry_supportsConfiguredLanguagesAndFallbacksToDefault() {
        assertTrue(AppLanguageRegistry.supportedCodes.containsAll(listOf("vi", "en")))
        assertEquals("vi", AppLanguageRegistry.normalizeCode("VI"))
        assertEquals("en", AppLanguageRegistry.normalizeCode(" en "))
        assertEquals("vi", AppLanguageRegistry.normalizeCode("ja"))
        assertEquals("vi", AppLanguageRegistry.normalizeCode(null))
        assertEquals("English", AppLanguageRegistry.findByCode("en").nativeName)
        assertEquals("Tiếng Việt", AppLanguageRegistry.findByCode("unknown").nativeName)
    }

    @Test
    fun resolveColorScheme_appliesAllFourAccentColorsAndLightDarkModes() {
        assertEquals(AccentBlue, resolveColorScheme(darkTheme = false, "#2196F3").primary)
        assertEquals(AccentGreen, resolveColorScheme(darkTheme = false, "#4CAF50").primary)
        assertEquals(AccentOrange, resolveColorScheme(darkTheme = false, "#FF7043").primary)
        assertEquals(AccentPurple, resolveColorScheme(darkTheme = false, "#9C27B0").primary)

        // Invalid hex falls back to default Blue
        assertEquals(AccentBlue, resolveColorScheme(darkTheme = false, "#123456").primary)

        // Light vs Dark background contrast
        assertEquals(LightBackground, resolveColorScheme(darkTheme = false, "#2196F3").background)
        assertEquals(DarkBackground, resolveColorScheme(darkTheme = true, "#2196F3").background)
    }

    @Test
    fun settingsStorage_updatesAndPersistsAllSettingsInFakeStore() = runBlocking {
        val storage = FakeSettingsStorage()

        storage.updateThemeMode(ThemeMode.DARK)
        storage.updateAccentColor("#9C27B0")
        storage.updateLanguage("en")
        storage.updateReminder15m(false)
        storage.updateNotificationSound(false)
        storage.updateDailySummary(true)

        val current = storage.getInitialSettings()
        assertEquals(ThemeMode.DARK, current.themeMode)
        assertEquals("#9C27B0", current.accentColorHex)
        assertEquals("en", current.languageCode)
        assertFalse(current.notifyReminder15m)
        assertFalse(current.notifySound)
        assertTrue(current.notifyDailySummary)

        val uiState = SettingsUiState(settings = current, userInitials = "K", isLoading = false)
        assertEquals("English", uiState.currentLanguage.nativeName)
        assertEquals("#9C27B0", uiState.normalizedAccentHex)
    }
}

