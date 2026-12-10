package com.example.bai02.data.model

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.bai02.R

/**
 * Enum đóng gói các tab điều hướng dưới đáy (OOP - Type-safe Enumeration).
 * Sử dụng @StringRes để hỗ trợ đa ngôn ngữ tự động khi đổi Locale.
 */
enum class HomeTab(
    @StringRes val labelResId: Int,
    val icon: ImageVector
) {
    HOME(
        labelResId = R.string.nav_home,
        icon = Icons.Default.Home
    ),
    TASKS(
        labelResId = R.string.nav_tasks,
        icon = Icons.Default.FormatListBulleted
    ),
    NOTIFICATIONS(
        labelResId = R.string.nav_notifications,
        icon = Icons.Outlined.Notifications
    ),
    SETTINGS(
        labelResId = R.string.nav_settings,
        icon = Icons.Default.Tune
    )
}
