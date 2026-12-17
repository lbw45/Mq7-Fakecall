package com.mq7.fakecall.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color

/**
 * "深空科技"品牌配色（UI Design System 推荐色板）。
 * 紫色主色传达隐秘/科技感，青色辅助，珊瑚粉强调。
 * 不再使用 Material 动态取色——保证品牌视觉一致性。
 */
private val DeepSpaceLight = lightColorScheme(
    primary = Color(0xFF6C63FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E1FF),
    onPrimaryContainer = Color(0xFF1B1464),
    secondary = Color(0xFF00A8A8),
    onSecondary = Color.White,
    tertiary = Color(0xFFFF6584),
    background = Color(0xFFF7F7FB),
    onBackground = Color(0xFF1A1A2E),
    surface = Color.White,
    onSurface = Color(0xFF1A1A2E),
    surfaceVariant = Color(0xFFEEEEF6),
    onSurfaceVariant = Color(0xFF5A5A72),
    outlineVariant = Color(0xFFDDDDF0),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
)

private val DeepSpaceDark = darkColorScheme(
    primary = Color(0xFF8B84FF),
    onPrimary = Color(0xFF14104A),
    primaryContainer = Color(0xFF2E2880),
    onPrimaryContainer = Color(0xFFE4E1FF),
    secondary = Color(0xFF3ECFCF),
    onSecondary = Color(0xFF00201F),
    tertiary = Color(0xFFFF6584),
    background = Color(0xFF0D0D1A),
    onBackground = Color(0xFFE8E8F2),
    surface = Color(0xFF161626),
    onSurface = Color(0xFFE8E8F2),
    surfaceVariant = Color(0xFF23233A),
    onSurfaceVariant = Color(0xFFB0B0C8),
    outlineVariant = Color(0xFF32324E),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
)

@Composable
fun Mq7FakecallTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colorScheme = if (darkTheme) DeepSpaceDark else DeepSpaceLight

    SideEffect {
        val window = (context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = colorScheme.background.toArgb()
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
