package com.hector.devicemanager.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class HectorExtendedColors(
    val isDark: Boolean,
    val accentGreen: Color,
    val accentCyan: Color,
    val warningOrange: Color,
    val dangerRed: Color,
    val surfaceGlass: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val textMuted: Color
)

val LocalHectorColors = staticCompositionLocalOf {
    HectorExtendedColors(
        isDark = true,
        accentGreen = HectorNeonGreen,
        accentCyan = HectorCyan,
        warningOrange = HectorWarningOrange,
        dangerRed = HectorDangerRed,
        surfaceGlass = HectorSurfaceGlass,
        borderSubtle = HectorBorderSubtle,
        borderStrong = HectorBorderStrong,
        textMuted = HectorTextMuted
    )
}

private val HectorDarkColorScheme = darkColorScheme(
    primary = HectorNeonGreen,
    onPrimary = Color(0xFF041A10),
    primaryContainer = Color(0xFF0C3325),
    onPrimaryContainer = HectorNeonGreen,
    secondary = HectorCyan,
    onSecondary = Color(0xFF041920),
    secondaryContainer = Color(0xFF0D2D38),
    onSecondaryContainer = HectorCyan,
    tertiary = HectorWarningOrange,
    onTertiary = Color(0xFF231500),
    error = HectorDangerRed,
    onError = Color(0xFF2A0409),
    errorContainer = Color(0xFF3A1016),
    onErrorContainer = HectorDangerRed,
    background = HectorBgPrimary,
    onBackground = HectorTextPrimary,
    surface = HectorBgSecondary,
    onSurface = HectorTextPrimary,
    surfaceVariant = HectorSurfaceElevated,
    onSurfaceVariant = HectorTextSecondary,
    outline = HectorBorderStrong,
    outlineVariant = HectorBorderSubtle
)

private val HectorLightColorScheme = lightColorScheme(
    primary = HectorLightGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F5E7),
    onPrimaryContainer = Color(0xFF003821),
    secondary = HectorLightCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD4F1F8),
    onSecondaryContainer = Color(0xFF00323D),
    tertiary = HectorLightOrange,
    onTertiary = Color.White,
    error = HectorLightRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD9),
    onErrorContainer = Color(0xFF410008),
    background = HectorLightBgPrimary,
    onBackground = HectorLightTextPrimary,
    surface = HectorLightBgSecondary,
    onSurface = HectorLightTextPrimary,
    surfaceVariant = HectorLightSurfaceElevated,
    onSurfaceVariant = HectorLightTextSecondary,
    outline = HectorLightBorder,
    outlineVariant = HectorLightBorder
)

val HectorShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HectorTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HectorDarkColorScheme else HectorLightColorScheme
    val extendedColors = if (darkTheme) {
        HectorExtendedColors(
            isDark = true,
            accentGreen = HectorNeonGreen,
            accentCyan = HectorCyan,
            warningOrange = HectorWarningOrange,
            dangerRed = HectorDangerRed,
            surfaceGlass = HectorSurfaceGlass,
            borderSubtle = HectorBorderSubtle,
            borderStrong = HectorBorderStrong,
            textMuted = HectorTextMuted
        )
    } else {
        HectorExtendedColors(
            isDark = false,
            accentGreen = HectorLightGreen,
            accentCyan = HectorLightCyan,
            warningOrange = HectorLightOrange,
            dangerRed = HectorLightRed,
            surfaceGlass = Color(0xEEFFFFFF),
            borderSubtle = HectorLightBorder,
            borderStrong = Color(0xFFB3C7D6),
            textMuted = Color(0xFF6D8091)
        )
    }

    CompositionLocalProvider(LocalHectorColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HectorTypography,
            shapes = HectorShapes,
            content = content
        )
    }
}
