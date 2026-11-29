package com.infer.adguardhome.ui.oneui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class OneUiColors(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val cardElevated: Color,
    val divider: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val adGuardGreen: Color,
    val adGuardGreenContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val purple: Color,
    val purpleContainer: Color,
    val navBarBackground: Color,
    val inputBackground: Color,
    val switchOffTrack: Color,
    val switchThumb: Color,
)

private val OneUiDarkColors = OneUiColors(
    isDark = true,
    background = Color(0xFF000000),
    card = Color(0xFF17171A),
    cardElevated = Color(0xFF232328),
    divider = Color(0xFF2C2C32),
    border = Color(0xFF25252B),
    textPrimary = Color(0xFFFAFAFC),
    textSecondary = Color(0xFF9C9CA4),
    textTertiary = Color(0xFF6B6B74),
    accent = Color(0xFF3E82FF),
    onAccent = Color(0xFFFFFFFF),
    accentContainer = Color(0xFF132544),
    adGuardGreen = Color(0xFF68BC71),
    adGuardGreenContainer = Color(0xFF132B18),
    warning = Color(0xFFFFB020),
    warningContainer = Color(0xFF33240B),
    danger = Color(0xFFF2555A),
    dangerContainer = Color(0xFF381417),
    purple = Color(0xFFA77BFF),
    purpleContainer = Color(0xFF261A3D),
    navBarBackground = Color(0xF21B1B20),
    inputBackground = Color(0xFF222228),
    switchOffTrack = Color(0xFF474750),
    switchThumb = Color(0xFFFAFAFC),
)

private val OneUiLightColors = OneUiColors(
    isDark = false,
    background = Color(0xFFF5F6F8),
    card = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFF0F1F5),
    divider = Color(0xFFE7E8ED),
    border = Color(0xFFE3E4EA),
    textPrimary = Color(0xFF0A0A0D),
    textSecondary = Color(0xFF63636B),
    textTertiary = Color(0xFF93939C),
    accent = Color(0xFF0381FE),
    onAccent = Color(0xFFFFFFFF),
    accentContainer = Color(0xFFE3F0FF),
    adGuardGreen = Color(0xFF2A9D48),
    adGuardGreenContainer = Color(0xFFE4F6E8),
    warning = Color(0xFFD98200),
    warningContainer = Color(0xFFFFF2DB),
    danger = Color(0xFFD9383E),
    dangerContainer = Color(0xFFFDE7E8),
    purple = Color(0xFF7B4DFF),
    purpleContainer = Color(0xFFF1EBFF),
    navBarBackground = Color(0xF5FFFFFF),
    inputBackground = Color(0xFFEEEEF3),
    switchOffTrack = Color(0xFFC8C8D0),
    switchThumb = Color(0xFFFFFFFF),
)

val LocalOneUiColors = staticCompositionLocalOf { OneUiDarkColors }

object OneUiTheme {
    val colors: OneUiColors
        @Composable
        get() = LocalOneUiColors.current
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val OneUiTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 21.sp,
        lineHeight = 27.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun AdGuardOneUiTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val baseColors = if (isDark) OneUiDarkColors else OneUiLightColors

    val colors = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dyn = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        baseColors.copy(
            accent = dyn.primary,
            onAccent = dyn.onPrimary,
            accentContainer = dyn.primaryContainer,
        )
    } else {
        baseColors
    }

    val materialColors = if (isDark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentContainer,
            secondary = colors.adGuardGreen,
            background = colors.background,
            surface = colors.card,
            surfaceVariant = colors.cardElevated,
            onBackground = colors.textPrimary,
            onSurface = colors.textPrimary,
            onSurfaceVariant = colors.textSecondary,
            error = colors.danger,
            outline = colors.divider,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentContainer,
            secondary = colors.adGuardGreen,
            background = colors.background,
            surface = colors.card,
            surfaceVariant = colors.cardElevated,
            onBackground = colors.textPrimary,
            onSurface = colors.textPrimary,
            onSurfaceVariant = colors.textSecondary,
            error = colors.danger,
            outline = colors.divider,
        )
    }

    CompositionLocalProvider(LocalOneUiColors provides colors) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = OneUiTypography,
            content = content,
        )
    }
}
