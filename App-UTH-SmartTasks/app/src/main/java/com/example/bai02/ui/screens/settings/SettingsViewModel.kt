package com.example.bai02.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.local.ThemeMode
import com.example.bai02.data.model.AppLanguageRegistry
import com.example.bai02.data.model.SettingsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel quản lý trạng thái và thao tác của màn hình Cài đặt (MVVM).
 * Nhận [SettingsStorage] qua constructor để dễ dàng Unit Test mà không phụ thuộc Context.
 */
class SettingsViewModel(
    private val settingsStorage: SettingsStorage,
    initialUserInitials: String = "K",
    private val onApplyLocale: (String) -> Unit = {},
    private val onSyncNotificationSchedules: suspend () -> Unit = {}
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(userInitials = initialUserInitials)
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsStorage.settingsFlow.collect { latestSettings ->
                _uiState.update { current ->
                    current.copy(
                        settings = latestSettings,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            settingsStorage.updateThemeMode(mode)
        }
    }

    fun updateUserInitials(initials: String) {
        val clean = initials.trim().ifEmpty { "K" }
        _uiState.update { current ->
            if (current.userInitials == clean) current else current.copy(userInitials = clean)
        }
    }

    fun onAccentColorSelected(hexColor: String) {
        viewModelScope.launch {
            settingsStorage.updateAccentColor(hexColor)
        }
    }

    fun onLanguageSheetToggle(visible: Boolean) {
        _uiState.update { it.copy(isLanguageSheetVisible = visible) }
    }

    fun onLanguageSelected(languageCode: String) {
        val normalized = AppLanguageRegistry.normalizeCode(languageCode)
        _uiState.update { it.copy(isLanguageSheetVisible = false) }
        viewModelScope.launch {
            settingsStorage.updateLanguage(normalized)
            onApplyLocale(normalized)
        }
    }

    fun onReminder15mChanged(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.updateReminder15m(enabled)
            onSyncNotificationSchedules()
        }
    }

    fun onNotificationSoundChanged(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.updateNotificationSound(enabled)
        }
    }

    fun onDailySummaryChanged(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.updateDailySummary(enabled)
            onSyncNotificationSchedules()
        }
    }

    fun onUpcomingChanged(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.updateUpcomingEnabled(enabled)
            onSyncNotificationSchedules()
        }
    }

    fun onOverdueChanged(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.updateOverdueEnabled(enabled)
            onSyncNotificationSchedules()
        }
    }

    fun onAchievementChanged(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.updateAchievementEnabled(enabled)
        }
    }

    fun onDefaultReminderEnabledChanged(enabled: Boolean) {
        viewModelScope.launch {
            settingsStorage.updateDefaultReminderEnabled(enabled)
        }
    }

    fun onDefaultReminderOffsetChanged(minutes: Int) {
        viewModelScope.launch {
            settingsStorage.updateDefaultReminderOffsetMinutes(minutes)
        }
    }

    fun onNotificationPermissionAsked() {
        viewModelScope.launch {
            settingsStorage.markNotificationPermissionAsked()
        }
    }

    class Factory(
        private val settingsStorage: SettingsStorage,
        private val userInitials: String = "K",
        private val onApplyLocale: (String) -> Unit = {},
        private val onSyncNotificationSchedules: suspend () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                return SettingsViewModel(
                    settingsStorage = settingsStorage,
                    initialUserInitials = userInitials,
                    onApplyLocale = onApplyLocale,
                    onSyncNotificationSchedules = onSyncNotificationSchedules
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

