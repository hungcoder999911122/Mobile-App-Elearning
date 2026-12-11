package com.example.bai02.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.bai02.worker.NotificationPermissionState
import com.example.bai02.worker.TaskNotificationHelper
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bai02.BuildConfig
import com.example.bai02.R
import com.example.bai02.data.local.LocaleHelper
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.data.local.ThemeMode
import com.example.bai02.data.model.AccentColorOption
import com.example.bai02.data.model.AccentColorPalette
import com.example.bai02.data.model.AppLanguage
import com.example.bai02.data.model.AppLanguageRegistry
import com.example.bai02.data.model.SettingsUiState
import com.example.bai02.ui.theme.SwitchGreenActive

/**
 * Màn hình Cài đặt (Stateful Composable).
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    settingsStorage: SettingsStorage? = null,
    userInitials: String = "K",
    onSyncNotificationSchedules: suspend () -> Unit = {},
    onNavigateToProfile: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionCheckVersion by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionCheckVersion++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val resolvedStorage = settingsStorage ?: SettingsManager(context.applicationContext)
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            settingsStorage = resolvedStorage,
            userInitials = userInitials,
            onApplyLocale = LocaleHelper::applyLocale,
            onSyncNotificationSchedules = onSyncNotificationSchedules
        )
    )
    val uiState by settingsViewModel.uiState.collectAsState()

    val permissionState = remember(
        permissionCheckVersion,
        uiState.settings.notificationPermissionAsked
    ) {
        val shouldShowRationale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null) {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            false
        }
        TaskNotificationHelper.resolvePermissionState(
            context = context,
            wasAskedBefore = uiState.settings.notificationPermissionAsked,
            shouldShowRationale = shouldShowRationale
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        settingsViewModel.onNotificationPermissionAsked()
        permissionCheckVersion++
        if (granted) {
            settingsViewModel.onUpcomingChanged(uiState.settings.notifyUpcoming)
        }
    }

    LaunchedEffect(userInitials) {
        settingsViewModel.updateUserInitials(userInitials)
    }

    SettingsScreenContent(
        uiState = uiState,
        permissionState = permissionState,
        modifier = modifier,
        onAvatarClick = onNavigateToProfile,
        onThemeModeSelected = settingsViewModel::onThemeModeSelected,
        onAccentColorSelected = settingsViewModel::onAccentColorSelected,
        onPermissionActionClick = {
            when (permissionState) {
                NotificationPermissionState.NOT_GRANTED -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        TaskNotificationHelper.openAppNotificationSettings(context)
                    }
                }
                NotificationPermissionState.GRANTED,
                NotificationPermissionState.BLOCKED -> {
                    TaskNotificationHelper.openAppNotificationSettings(context)
                }
            }
        },
        onUpcomingChanged = settingsViewModel::onUpcomingChanged,
        onOverdueChanged = settingsViewModel::onOverdueChanged,
        onAchievementChanged = settingsViewModel::onAchievementChanged,
        onNotificationSoundChanged = settingsViewModel::onNotificationSoundChanged,
        onDailySummaryChanged = settingsViewModel::onDailySummaryChanged,
        onDefaultReminderEnabledChanged = settingsViewModel::onDefaultReminderEnabledChanged,
        onDefaultReminderOffsetChanged = settingsViewModel::onDefaultReminderOffsetChanged,
        onLanguageRowClick = { settingsViewModel.onLanguageSheetToggle(true) },
        onLanguageDismiss = { settingsViewModel.onLanguageSheetToggle(false) },
        onLanguageSelected = settingsViewModel::onLanguageSelected
    )
}

/**
 * Stateless Composable hiển thị giao diện Cài đặt theo mẫu thiết kế.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    modifier: Modifier = Modifier,
    permissionState: NotificationPermissionState = NotificationPermissionState.GRANTED,
    onAvatarClick: () -> Unit = {},
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    onAccentColorSelected: (String) -> Unit = {},
    onPermissionActionClick: () -> Unit = {},
    onUpcomingChanged: (Boolean) -> Unit = {},
    onOverdueChanged: (Boolean) -> Unit = {},
    onAchievementChanged: (Boolean) -> Unit = {},
    onNotificationSoundChanged: (Boolean) -> Unit = {},
    onDailySummaryChanged: (Boolean) -> Unit = {},
    onDefaultReminderEnabledChanged: (Boolean) -> Unit = {},
    onDefaultReminderOffsetChanged: (Int) -> Unit = {},
    onLanguageRowClick: () -> Unit = {},
    onLanguageDismiss: () -> Unit = {},
    onLanguageSelected: (String) -> Unit = {}
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp)
    ) {
        item { Spacer(modifier = Modifier.height(16.dp)) }

        // 1. Header: Tiêu đề "Cài đặt" + Avatar chữ cái đầu
        item {
            SettingsHeader(
                userInitials = uiState.userInitials,
                onAvatarClick = onAvatarClick
            )
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }

        // 2. Nhóm GIAO DIỆN
        item {
            SettingsSectionTitle(title = stringResource(R.string.settings_section_appearance))
            Spacer(modifier = Modifier.height(10.dp))
            AppearanceSettingsCard(
                selectedTheme = uiState.settings.themeMode,
                selectedAccentHex = uiState.normalizedAccentHex,
                onThemeModeSelected = onThemeModeSelected,
                onAccentColorSelected = onAccentColorSelected
            )
        }

        item { Spacer(modifier = Modifier.height(22.dp)) }

        // 3. Nhóm THÔNG BÁO
        item {
            SettingsSectionTitle(title = stringResource(R.string.settings_section_notifications))
            Spacer(modifier = Modifier.height(10.dp))
            NotificationSettingsCard(
                permissionState = permissionState,
                upcomingEnabled = uiState.settings.notifyUpcoming,
                overdueEnabled = uiState.settings.notifyOverdue,
                achievementEnabled = uiState.settings.notifyAchievement,
                soundEnabled = uiState.settings.notifySound,
                dailySummary = uiState.settings.notifyDailySummary,
                defaultReminderEnabled = uiState.settings.defaultReminderEnabled,
                defaultReminderOffsetMinutes = uiState.settings.defaultReminderOffsetMinutes,
                onPermissionActionClick = onPermissionActionClick,
                onUpcomingChanged = onUpcomingChanged,
                onOverdueChanged = onOverdueChanged,
                onAchievementChanged = onAchievementChanged,
                onNotificationSoundChanged = onNotificationSoundChanged,
                onDailySummaryChanged = onDailySummaryChanged,
                onDefaultReminderEnabledChanged = onDefaultReminderEnabledChanged,
                onDefaultReminderOffsetChanged = onDefaultReminderOffsetChanged
            )
        }

        item { Spacer(modifier = Modifier.height(22.dp)) }

        // 4. Nhóm CHUNG
        item {
            SettingsSectionTitle(title = stringResource(R.string.settings_section_general))
            Spacer(modifier = Modifier.height(10.dp))
            GeneralSettingsCard(
                currentLanguageName = stringResource(uiState.currentLanguage.labelResId),
                onLanguageClick = onLanguageRowClick
            )
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }

    if (uiState.isLanguageSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = onLanguageDismiss,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            LanguagePickerSheetContent(
                languages = AppLanguageRegistry.supportedLanguages,
                selectedCode = uiState.currentLanguage.code,
                onLanguageSelected = onLanguageSelected
            )
        }
    }
}

@Composable
private fun SettingsHeader(
    userInitials: String,
    onAvatarClick: () -> Unit
) {
    val profileDesc = stringResource(R.string.settings_avatar_content_desc)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(onClick = onAvatarClick)
                .semantics { contentDescription = profileDesc },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = userInitials,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun AppearanceSettingsCard(
    selectedTheme: ThemeMode,
    selectedAccentHex: String,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAccentColorSelected: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ThemePreviewOption(
                    mode = ThemeMode.LIGHT,
                    label = stringResource(R.string.settings_theme_light),
                    isSelected = selectedTheme == ThemeMode.LIGHT,
                    onClick = { onThemeModeSelected(ThemeMode.LIGHT) },
                    modifier = Modifier.weight(1f)
                )
                ThemePreviewOption(
                    mode = ThemeMode.DARK,
                    label = stringResource(R.string.settings_theme_dark),
                    isSelected = selectedTheme == ThemeMode.DARK,
                    onClick = { onThemeModeSelected(ThemeMode.DARK) },
                    modifier = Modifier.weight(1f)
                )
                ThemePreviewOption(
                    mode = ThemeMode.SYSTEM,
                    label = stringResource(R.string.settings_theme_system),
                    isSelected = selectedTheme == ThemeMode.SYSTEM,
                    onClick = { onThemeModeSelected(ThemeMode.SYSTEM) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_accent_color),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccentColorPalette.options.forEach { option ->
                        AccentColorDot(
                            option = option,
                            isSelected = selectedAccentHex.equals(option.hex, ignoreCase = true),
                            onClick = { onAccentColorSelected(option.hex) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewOption(
    mode: ThemeMode,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
            color = Color.Transparent
        ) {
            when (mode) {
                ThemeMode.LIGHT -> ThemeMockupBox(
                    bgColor = Color(0xFFF8FAFC),
                    barColor = Color(0xFFE2E8F0),
                    cardColor = Color.White
                )

                ThemeMode.DARK -> ThemeMockupBox(
                    bgColor = Color(0xFF0B0F17),
                    barColor = Color(0xFF334155),
                    cardColor = Color(0xFF1E293B)
                )

                ThemeMode.SYSTEM -> Row(modifier = Modifier.fillMaxSize()) {
                    ThemeMockupBox(
                        bgColor = Color(0xFFF8FAFC),
                        barColor = Color(0xFFE2E8F0),
                        cardColor = Color.White,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    ThemeMockupBox(
                        bgColor = Color(0xFF0B0F17),
                        barColor = Color(0xFF334155),
                        cardColor = Color(0xFF1E293B),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun ThemeMockupBox(
    bgColor: Color,
    barColor: Color,
    cardColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(barColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(cardColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(cardColor)
        )
    }
}

@Composable
private fun AccentColorDot(
    option: AccentColorOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val dotColor = Color(option.colorValue)
    val label = stringResource(option.labelResId)
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(
                if (isSelected) {
                    Modifier
                        .border(2.dp, dotColor, CircleShape)
                        .padding(3.dp)
                } else {
                    Modifier.padding(2.dp)
                }
            )
            .clip(CircleShape)
            .background(dotColor)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
    )
}

@Composable
private fun NotificationSettingsCard(
    permissionState: NotificationPermissionState,
    upcomingEnabled: Boolean,
    overdueEnabled: Boolean,
    achievementEnabled: Boolean,
    soundEnabled: Boolean,
    dailySummary: Boolean,
    defaultReminderEnabled: Boolean,
    defaultReminderOffsetMinutes: Int,
    onPermissionActionClick: () -> Unit,
    onUpcomingChanged: (Boolean) -> Unit,
    onOverdueChanged: (Boolean) -> Unit,
    onAchievementChanged: (Boolean) -> Unit,
    onNotificationSoundChanged: (Boolean) -> Unit,
    onDailySummaryChanged: (Boolean) -> Unit,
    onDefaultReminderEnabledChanged: (Boolean) -> Unit,
    onDefaultReminderOffsetChanged: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // A. Trạng thái quyền hệ thống
            val permissionStatusText = when (permissionState) {
                NotificationPermissionState.GRANTED -> stringResource(R.string.settings_notify_permission_granted)
                NotificationPermissionState.NOT_GRANTED -> stringResource(R.string.settings_notify_permission_not_granted)
                NotificationPermissionState.BLOCKED -> stringResource(R.string.settings_notify_permission_blocked)
            }
            val permissionActionText = when (permissionState) {
                NotificationPermissionState.NOT_GRANTED -> stringResource(R.string.settings_notify_permission_enable)
                NotificationPermissionState.GRANTED,
                NotificationPermissionState.BLOCKED -> stringResource(R.string.settings_notify_permission_open_settings)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPermissionActionClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_notify_permission_title),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = permissionStatusText,
                        fontSize = 12.sp,
                        color = if (permissionState == NotificationPermissionState.GRANTED) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = permissionActionText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            SettingsDivider()
            NotificationSwitchRow(
                title = stringResource(R.string.settings_notify_upcoming_title),
                subtitle = stringResource(R.string.settings_notify_upcoming_subtitle),
                checked = upcomingEnabled,
                onCheckedChange = onUpcomingChanged
            )
            SettingsDivider()
            NotificationSwitchRow(
                title = stringResource(R.string.settings_notify_overdue_title),
                subtitle = stringResource(R.string.settings_notify_overdue_subtitle),
                checked = overdueEnabled,
                onCheckedChange = onOverdueChanged
            )
            SettingsDivider()
            NotificationSwitchRow(
                title = stringResource(R.string.settings_notify_achievement_title),
                subtitle = stringResource(R.string.settings_notify_achievement_subtitle),
                checked = achievementEnabled,
                onCheckedChange = onAchievementChanged
            )
            SettingsDivider()
            NotificationSwitchRow(
                title = stringResource(R.string.settings_notify_summary_title),
                subtitle = stringResource(R.string.settings_notify_summary_subtitle),
                checked = dailySummary,
                onCheckedChange = onDailySummaryChanged
            )
            SettingsDivider()
            NotificationSwitchRow(
                title = stringResource(R.string.settings_notify_sound_title),
                subtitle = stringResource(R.string.settings_notify_sound_subtitle),
                checked = soundEnabled,
                onCheckedChange = onNotificationSoundChanged
            )
            SettingsDivider()
            NotificationSwitchRow(
                title = stringResource(R.string.settings_notify_default_reminder_title),
                subtitle = stringResource(R.string.settings_notify_default_reminder_subtitle),
                checked = defaultReminderEnabled,
                onCheckedChange = onDefaultReminderEnabledChanged
            )
            if (defaultReminderEnabled) {
                SettingsDivider()
                val offsetOptions = listOf(15, 30, 60, 1440)
                val offsetLabel = when (defaultReminderOffsetMinutes) {
                    30 -> stringResource(R.string.create_remind_before_30m)
                    60 -> stringResource(R.string.create_remind_before_1h)
                    1440 -> stringResource(R.string.create_remind_before_1d)
                    else -> stringResource(R.string.create_remind_before_15m)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val idx = offsetOptions.indexOf(defaultReminderOffsetMinutes)
                            val next = offsetOptions[(idx + 1) % offsetOptions.size]
                            onDefaultReminderOffsetChanged(next)
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_notify_default_offset_title),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = offsetLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
        thickness = 0.8.dp
    )
}

@Composable
private fun NotificationSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = MaterialTheme.colorScheme.outlineVariant,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun GeneralSettingsCard(
    currentLanguageName: String,
    onLanguageClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onLanguageClick)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_language_label),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = currentLanguageName,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
                thickness = 0.8.dp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_about_label),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LanguagePickerSheetContent(
    languages: List<AppLanguage>,
    selectedCode: String,
    onLanguageSelected: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_language_picker_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(12.dp))

        languages.forEach { language ->
            val isSelected = language.code == selectedCode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onLanguageSelected(language.code) }
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(language.labelResId),
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

