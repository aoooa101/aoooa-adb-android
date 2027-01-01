package com.aoooa.adb.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * 主题模式：暗色 / 亮色 / 跟随系统
 */
enum class ThemeMode(val id: Int, val labelZh: String, val labelEn: String, val labelRu: String) {
    SYSTEM(0, "跟随系统", "Follow System", "Как в системе"),
    DARK(1, "暗色", "Dark", "Тёмная"),
    LIGHT(2, "亮色", "Light", "Светлая");

    companion object {
        fun fromId(id: Int): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

private val DarkColors = darkColorScheme(
    primary = AoooaAdbBlueLight,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = AoooaAdbBlueDark,
    background = DarkBg,
    onBackground = androidx.compose.ui.graphics.Color(0xFFF8FAFC),
    surface = DarkCard,
    onSurface = androidx.compose.ui.graphics.Color(0xFFF8FAFC),
    surfaceVariant = DarkCardSub,
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF94A3B8),
    outline = DarkBorder,
    error = ErrorRed,
)

private val LightColors = lightColorScheme(
    primary = AoooaAdbBlue,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = AoooaAdbBlueLight,
    background = LightBg,
    onBackground = androidx.compose.ui.graphics.Color(0xFF0F172A),
    surface = LightCard,
    onSurface = androidx.compose.ui.graphics.Color(0xFF0F172A),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFF1F5F9),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF64748B),
    outline = LightBorder,
    error = ErrorRed,
)

@Composable
fun AoooaAdbTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    primaryColor: androidx.compose.ui.graphics.Color? = null,
    content: @Composable () -> Unit
) {
    val darkTheme = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val baseScheme = if (darkTheme) DarkColors else LightColors
    val finalScheme = if (primaryColor != null) {
        baseScheme.copy(
            primary = primaryColor,
            primaryContainer = primaryColor.copy(alpha = if (darkTheme) 0.35f else 0.2f),
            onPrimaryContainer = if (darkTheme) androidx.compose.ui.graphics.Color.White else primaryColor
        )
    } else baseScheme

    MaterialTheme(
        colorScheme = finalScheme,
        content = content
    )
}
