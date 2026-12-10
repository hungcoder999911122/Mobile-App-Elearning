package com.example.bai02.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.ThemeMode

private data class AccentPaletteTokens(
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color
)

private val AccentTokenMap: Map<String, AccentPaletteTokens> = mapOf(
    "#2196F3" to AccentPaletteTokens(
        lightPrimary = AccentBlue,
        lightContainer = AccentBlueContainerLight,
        lightOnContainer = Color(0xFF0D47A1),
        darkPrimary = AccentBlueDark,
        darkContainer = AccentBlueContainerDark,
        darkOnContainer = Color(0xFFBBDEFB)
    ),
    "#4CAF50" to AccentPaletteTokens(
        lightPrimary = AccentGreen,
        lightContainer = AccentGreenContainerLight,
        lightOnContainer = Color(0xFF1B5E20),
        darkPrimary = AccentGreenDark,
        darkContainer = AccentGreenContainerDark,
        darkOnContainer = Color(0xFFC8E6C9)
    ),
    "#FF7043" to AccentPaletteTokens(
        lightPrimary = AccentOrange,
        lightContainer = AccentOrangeContainerLight,
        lightOnContainer = Color(0xFFBF360C),
        darkPrimary = AccentOrangeDark,
        darkContainer = AccentOrangeContainerDark,
        darkOnContainer = Color(0xFFFFCCBC)
    ),
    "#9C27B0" to AccentPaletteTokens(
        lightPrimary = AccentPurple,
        lightContainer = AccentPurpleContainerLight,
        lightOnContainer = Color(0xFF4A148C),
        darkPrimary = AccentPurpleDark,
        darkContainer = AccentPurpleContainerDark,
        darkOnContainer = Color(0xFFE1BEE7)
    )
)

/**
 * Tạo ColorScheme tương ứng với [darkTheme] và [accentColorHex].
 * Tự động chuẩn hóa mã màu hợp lệ để tránh lỗi khi nhận dữ liệu cũ/không hợp lệ.
 */
fun resolveColorScheme(
    darkTheme: Boolean,
    accentColorHex: String = SettingsManager.DEFAULT_ACCENT_COLOR
): ColorScheme {
    val normalizedHex = SettingsManager.normalizeAccentColor(accentColorHex)
    val tokens = AccentTokenMap[normalizedHex]
        ?: AccentTokenMap.getValue(SettingsManager.DEFAULT_ACCENT_COLOR)

    return if (darkTheme) {
        darkColorScheme(
            primary = tokens.darkPrimary,
            onPrimary = Color(0xFF0F172A),
            primaryContainer = tokens.darkContainer,
            onPrimaryContainer = tokens.darkOnContainer,
            secondary = tokens.darkPrimary,
            onSecondary = Color(0xFF0F172A),
            background = DarkBackground,
            onBackground = DarkOnBackground,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outlineVariant = DarkOutlineVariant
        )
    } else {
        lightColorScheme(
            primary = tokens.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = tokens.lightContainer,
            onPrimaryContainer = tokens.lightOnContainer,
            secondary = tokens.lightPrimary,
            onSecondary = Color.White,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outlineVariant = LightOutlineVariant
        )
    }
}

@Composable
fun Bai01Theme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColorHex: String = SettingsManager.DEFAULT_ACCENT_COLOR,
    // Ưu tiên Accent Color người dùng chọn thay cho Android Dynamic Color
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> resolveColorScheme(darkTheme = darkTheme, accentColorHex = accentColorHex)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
