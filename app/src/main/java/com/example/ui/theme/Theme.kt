package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HeroVerseDarkColorScheme = darkColorScheme(
    primary = PrimaryCyan,
    onPrimary = BackgroundDark,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = PrimaryCyan,
    secondary = SecondaryPurple,
    onSecondary = TextPrimary,
    secondaryContainer = SurfaceVariantDark,
    onSecondaryContainer = AccentPurpleGlow,
    tertiary = AccentCrimson,
    onTertiary = TextPrimary,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondary,
    outline = CardStroke,
    outlineVariant = CardStrokeSubtle
)

@Composable
fun HeroVerseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HeroVerseDarkColorScheme,
        typography = Typography,
        content = content
    )
}

