package com.tuxunsentry.android.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// 真正的 M3 Expressive（material3 1.5.0，BOM 2026.11.01）。
// 注意：expressiveLightColorScheme() 不带任何参数（CI 47535410263
// 实测：传 primary 就报 "No parameter with name 'primary' found"），
// 它只是 MaterialExpressiveTheme 的默认浅色盘；品牌色（青色）继续
// 用 lightColorScheme() 传，MaterialExpressiveTheme 接受任意
// ColorScheme。1.5.0 里也没有 expressiveDarkColorScheme()，
// 深色继续用 darkColorScheme()。
private val LightColors = lightColorScheme(
    primary = Color(0xFF00696D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF6FF7F8),
    onPrimaryContainer = Color(0xFF002020),
    secondary = Color(0xFF4A6364),
    tertiary = Color(0xFF7D5260),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surface = Color(0xFFFAFDFC),
    surfaceContainerLow = Color(0xFFF0F4F3),
    surfaceContainer = Color(0xFFECEFF0),
    surfaceContainerHigh = Color(0xFFE6E9EA),
    onSurface = Color(0xFF191C1C),
    onSurfaceVariant = Color(0xFF3F4848),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DD8E6),
    onPrimary = Color(0xFF00363A),
    primaryContainer = Color(0xFF004F53),
    onPrimaryContainer = Color(0xFF6FF7F8),
    secondary = Color(0xFFB0CCCD),
    tertiary = Color(0xFFEFB8C8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surface = Color(0xFF191C1C),
    surfaceContainerLow = Color(0xFF141818),
    surfaceContainer = Color(0xFF1D2020),
    surfaceContainerHigh = Color(0xFF282B2B),
    onSurface = Color(0xFFE0E3E2),
    onSurfaceVariant = Color(0xFFBEC8C8),
)

// Expressive 形状档：1.5.0 在 Shapes 上加了 largeIncreased /
// extraLargeIncreased / extraExtraLarge 三档更大的圆角，
// 大卡用 extraLargeIncreased 才有 Expressive 那种圆润感。
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    largeIncreased = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(36.dp),
    extraExtraLarge = RoundedCornerShape(44.dp),
)

@Composable
fun TuxunSentryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialExpressiveTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        motionScheme = MotionScheme.expressive(),
        shapes = AppShapes,
        content = content,
    )
}
