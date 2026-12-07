package com.thecorporatedeveloper.moneymap.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4D8DFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF192E4F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = MoneyMapGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF065F46),
    onSecondaryContainer = Color(0xFFD1FAE5),
    error = MoneyMapRed,
    background = SurfaceDark,
    surface = SurfaceCardDark,
    onBackground = TextPrimaryDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceCardDark,
    onSurfaceVariant = TextSecondaryDark
)

private val LightColorScheme = lightColorScheme(
    primary = MoneyMapBlue,
    onPrimary = Color.White,
    primaryContainer = MoneyMapBlueLight,
    onPrimaryContainer = MoneyMapNavy,
    secondary = MoneyMapGreen,
    onSecondary = Color.White,
    secondaryContainer = MoneyMapGreenLight,
    onSecondaryContainer = Color(0xFF065F46),
    error = MoneyMapRed,
    background = SurfaceLight,
    surface = SurfaceCard,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextSecondary
)

@Composable
fun MoneyMapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: Color? = null,
    content: @Composable () -> Unit
) {
    val baseScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val colorScheme = if (accentColor != null) {
        val isDefaultBlue = accentColor == MoneyMapBlue || accentColor == Color(0xFF1A5CF6)
        val resolvedPrimary = when {
            isDefaultBlue && darkTheme -> Color(0xFF538BFF)
            isDefaultBlue -> Color(0xFF1A5CF6)
            darkTheme -> androidx.compose.ui.graphics.lerp(accentColor, Color.White, 0.22f)
            else -> accentColor
        }
        baseScheme.copy(primary = resolvedPrimary)
    } else {
        baseScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MoneyMapTypography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MoneyMapTheme(darkTheme = darkTheme, content = content)
}
