package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.example.data.model.UniverseType

private val HeroVerseDarkColorScheme = darkColorScheme(
    primary = AccentPrimary,
    onPrimary = BackgroundDark,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = AccentPrimary,
    secondary = AccentViolet,
    onSecondary = TextPrimary,
    secondaryContainer = SurfaceVariantDark,
    onSecondaryContainer = AccentVioletGlow,
    tertiary = AccentCrimson,
    onTertiary = TextPrimary,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondary,
    error = AccentCrimson,
    onError = TextPrimary,
    outline = CardStrokeStrong,
    outlineVariant = CardStrokeSubtle,
    scrim = ScrimBlack
)

/**
 * The accent currently in force.
 *
 * Defaults to the app's amber, but detail screens override it with the accent of
 * the universe being viewed so the whole screen — chips, rules, progress, icons —
 * shifts together instead of only the header image.
 */
val LocalUniverseAccent = compositionLocalOf { AccentPrimary }

fun accentFor(universe: UniverseType): Color = when (universe) {
    UniverseType.MCU -> MarvelRed
    UniverseType.DCU -> DCOrbitBlue
    UniverseType.SPIDER_VERSE -> SpiderVersePink
    UniverseType.X_MEN -> XMenGold
    UniverseType.ANIMATED_DC -> AnimatedDCSky
    UniverseType.ANIMATED_MARVEL -> AnimatedMarvelRose
    UniverseType.THE_BOYS -> TheBoysOrange
    UniverseType.INVINCIBLE -> InvincibleYellow
}

/**
 * Applies [universe]'s accent to everything inside [content], cross-fading when
 * the universe changes so navigating between titles feels continuous.
 */
@Composable
fun UniverseAccent(
    universe: UniverseType?,
    content: @Composable () -> Unit
) {
    val target = universe?.let(::accentFor) ?: AccentPrimary
    val accent by animateColorAsState(
        targetValue = target,
        animationSpec = tween(420),
        label = "universe_accent"
    )
    CompositionLocalProvider(LocalUniverseAccent provides accent, content = content)
}

@Composable
fun HeroVerseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HeroVerseDarkColorScheme,
        typography = Typography,
        shapes = HeroVerseShapes,
        content = content
    )
}
