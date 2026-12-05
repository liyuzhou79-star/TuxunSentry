package com.tuxunsentry.android.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tuxunsentry.android.logic.SentrySettings

// 紫色调色板（照 InstallerX 截图量的紫色调）。三个调色盘
// （Tonal Spot / Vibrant / Expressive）都是同一套紫色系、不同饱和度；
// 动态颜色开时（Android 12+）走系统取色。

/** 一个调色盘的种子色：浅色和深色各一套，由此拼出完整 ColorScheme。 */
private data class Palette(
    val primary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val tertiary: Color,
    val darkPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    /** 主页紫色状态卡的渐变起止色（浅色）。 */
    val statusFrom: Color,
    val statusTo: Color,
    /** 主页紫色状态卡的渐变起止色（深色）。 */
    val darkStatusFrom: Color,
    val darkStatusTo: Color,
)

private val TonalSpot = Palette(
    primary = Color(0xFF6750A4),
    primaryContainer = Color(0xFFE3D7FA),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    tertiary = Color(0xFF7D5260),
    darkPrimary = Color(0xFFD0BCFF),
    darkPrimaryContainer = Color(0xFF4F378B),
    darkOnPrimaryContainer = Color(0xFFEADDFF),
    statusFrom = Color(0xFFDCCFF8),
    statusTo = Color(0xFFCDBBF2),
    darkStatusFrom = Color(0xFF4F378B),
    darkStatusTo = Color(0xFF3D2A6E),
)

private val Vibrant = Palette(
    primary = Color(0xFF4C3BC7),
    primaryContainer = Color(0xFFE0D8FF),
    onPrimaryContainer = Color(0xFF1A0066),
    secondary = Color(0xFF5A4E8A),
    tertiary = Color(0xFF8A3D6B),
    darkPrimary = Color(0xFFCDBDFF),
    darkPrimaryContainer = Color(0xFF3D2A7A),
    darkOnPrimaryContainer = Color(0xFFE6DEFF),
    statusFrom = Color(0xFFD5C9FF),
    statusTo = Color(0xFFBFA8FF),
    darkStatusFrom = Color(0xFF3D2A7A),
    darkStatusTo = Color(0xFF2E1F5E),
)

private val Expressive = Palette(
    primary = Color(0xFF8E4EC6),
    primaryContainer = Color(0xFFF3D8FF),
    onPrimaryContainer = Color(0xFF340040),
    secondary = Color(0xFF6B5B7A),
    tertiary = Color(0xFFB03A7A),
    darkPrimary = Color(0xFFE3B8F0),
    darkPrimaryContainer = Color(0xFF5B2D73),
    darkOnPrimaryContainer = Color(0xFFF9D8FF),
    statusFrom = Color(0xFFF0D4F8),
    statusTo = Color(0xFFE3B8F0),
    darkStatusFrom = Color(0xFF5B2D73),
    darkStatusTo = Color(0xFF452055),
)

private fun paletteFor(name: String): Palette = when (name) {
    "vibrant" -> Vibrant
    "expressive" -> Expressive
    else -> TonalSpot
}


private fun lightScheme(p: Palette): ColorScheme = lightColorScheme(
    primary = p.primary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = p.primaryContainer,
    onPrimaryContainer = p.onPrimaryContainer,
    secondary = p.secondary,
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = p.tertiary,
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF2EEF7),
    surface = Color(0xFFF2EEF7),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFEFE9F2),
    surfaceContainerHigh = Color(0xFFE9E3EC),
    onSurface = Color(0xFF1D1B20),
    onSurfaceVariant = Color(0xFF5E5A66),
    outline = Color(0xFF79747E),
)

private fun darkScheme(p: Palette): ColorScheme = darkColorScheme(
    primary = p.darkPrimary,
    onPrimary = Color(0xFF381E72),
    primaryContainer = p.darkPrimaryContainer,
    onPrimaryContainer = p.darkOnPrimaryContainer,
    secondary = Color(0xFFCCC2DC),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF141218),
    surface = Color(0xFF141218),
    surfaceContainerLow = Color(0xFF1A181F),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF2B2831),
    onSurface = Color(0xFFE6E0E9),
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = Color(0xFF938F99),
)

/** AMOLED：深色下底、面全部纯黑；分组卡留 #0D0D0D 一档灰，
 * 卡与底之间看得出边界（surfaceContainerLow 纯黑会融进底里）。 */
private fun amoledScheme(base: ColorScheme): ColorScheme = base.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0D0D0D),
    surfaceContainer = Color(0xFF0D0D0D),
    surfaceContainerHigh = Color(0xFF141414),
)

// Expressive 形状档：大卡 28dp、分组分组卡 20dp、胶囊导航 36dp。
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

// 分组卡形状（照 InstallerX 主题设定页的构造）：组内卡 4dp 小缝连成
// 一组，外角 24dp 大圆角、组内相接的角 8dp 小而平。首卡上大下小，
// 中卡四角都小，末卡上小下大，单卡成组四角全大。
object GroupCardShapes {
    val single: RoundedCornerShape = RoundedCornerShape(24.dp)
    val first: RoundedCornerShape = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 24.dp,
        bottomStart = 8.dp,
        bottomEnd = 8.dp,
    )
    val middle: RoundedCornerShape = RoundedCornerShape(8.dp)
    val last: RoundedCornerShape = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = 8.dp,
        bottomStart = 24.dp,
        bottomEnd = 24.dp,
    )
}

/** 主题模式（存的值）→ 是否深色；"system" 跟系统。 */
fun resolveDark(settings: SentrySettings, systemDark: Boolean): Boolean =
    when (settings.themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }

/** 主页紫色状态卡的渐变色：按调色盘＋深浅取。 */
@Composable
fun statusGradient(settings: SentrySettings, dark: Boolean): Pair<Color, Color> {
    val p = paletteFor(settings.palette)
    return if (dark) p.darkStatusFrom to p.darkStatusTo else p.statusFrom to p.statusTo
}

@Composable
fun TuxunSentryTheme(
    settings: SentrySettings = SentrySettings(),
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val dark = resolveDark(settings, darkTheme)
    val palette = paletteFor(settings.palette)
    val context = LocalContext.current
    val colorScheme: ColorScheme = when {
        // 动态颜色：Android 12+ 才有系统取色，12 以下当没开。
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val base = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (dark && settings.amoled) amoledScheme(base) else base
        }
        dark -> {
            val base = darkScheme(palette)
            if (settings.amoled) amoledScheme(base) else base
        }
        else -> lightScheme(palette)
    }
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = AppShapes,
        content = content,
    )
}
