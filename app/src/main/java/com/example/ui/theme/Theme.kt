package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = QrBluePrimary,
    onPrimary = Color.White,
    primaryContainer = QrBlueContainer,
    onPrimaryContainer = QrBlueOnContainer,
    secondary = LightSurfaceVariant,
    onSecondary = LightOnSurface,
    secondaryContainer = LightSurfaceElevated,
    onSecondaryContainer = LightOnSurface,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    outlineVariant = LightOutlineStrong,
    error = DangerRedAccent,
    onError = Color.White,
    errorContainer = DangerRedBgLight,
    onErrorContainer = DangerRedAccent
)

private val DarkColorScheme = darkColorScheme(
    primary = QrBluePrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF172554),
    onPrimaryContainer = Color(0xFFBFDBFE),
    secondary = DarkSurfaceVariant,
    onSecondary = DarkOnSurface,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkOnSurface,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutlineStrong,
    error = DangerRedAccentDark,
    onError = Color(0xFF450A0A),
    errorContainer = DangerRedBgDark,
    onErrorContainer = DangerRedAccentDark
)

private val QrLogShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class SafetyColors(
    val safeBg: Color,
    val safeBorder: Color,
    val safeAccent: Color,
    val warnBg: Color,
    val warnBorder: Color,
    val warnAccent: Color,
    val dangerBg: Color,
    val dangerBorder: Color,
    val dangerAccent: Color
)

private val LightSafetyColors = SafetyColors(
    safeBg = SafeGreenBgLight,
    safeBorder = SafeGreenBorderLight,
    safeAccent = SafeGreenAccent,
    warnBg = WarnAmberBgLight,
    warnBorder = WarnAmberBorderLight,
    warnAccent = WarnAmberAccent,
    dangerBg = DangerRedBgLight,
    dangerBorder = DangerRedBorderLight,
    dangerAccent = DangerRedAccent
)

private val DarkSafetyColors = SafetyColors(
    safeBg = SafeGreenBgDark,
    safeBorder = SafeGreenBorderDark,
    safeAccent = SafeGreenAccentDark,
    warnBg = WarnAmberBgDark,
    warnBorder = WarnAmberBorderDark,
    warnAccent = WarnAmberAccentDark,
    dangerBg = DangerRedBgDark,
    dangerBorder = DangerRedBorderDark,
    dangerAccent = DangerRedAccentDark
)

val LocalSafetyColors = staticCompositionLocalOf { LightSafetyColors }

@Composable
fun QrLogTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val safetyColors = if (isDark) DarkSafetyColors else LightSafetyColors

    CompositionLocalProvider(LocalSafetyColors provides safetyColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QrLogTypography,
            shapes = QrLogShapes,
            content = content
        )
    }
}
