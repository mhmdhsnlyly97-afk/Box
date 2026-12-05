package com.mh.surprisebox.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.mh.surprisebox.domain.model.AppThemeMode

private val LightColorScheme = lightColorScheme(
    primary = BrandPurple,
    onPrimary = Color.White,
    primaryContainer = BrandPurpleLight,
    onPrimaryContainer = BrandPurpleDark,
    secondary = BrandBlue,
    onSecondary = Color.White,
    secondaryContainer = BrandBlueLight,
    onSecondaryContainer = Color(0xFF0A3A6B),
    tertiary = BrandCyan,
    onTertiary = Color(0xFF003238),
    tertiaryContainer = BrandCyanLight,
    onTertiaryContainer = Color(0xFF004750),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFE7E5F5),
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF1F0E5C),
    primaryContainer = Color(0xFF3E298C),
    onPrimaryContainer = Color(0xFFE9E2FF),
    secondary = DarkSecondary,
    onSecondary = Color(0xFF002B52),
    secondaryContainer = Color(0xFF194B7D),
    onSecondaryContainer = Color(0xFFD7ECFF),
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF00363D),
    tertiaryContainer = Color(0xFF11525B),
    onTertiaryContainer = Color(0xFFCFF8FD),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF2E2A4A),
)

@Composable
fun SurpriseBoxTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SurpriseBoxTypography,
            shapes = SurpriseBoxShapes,
            content = content,
        )
    }
}
