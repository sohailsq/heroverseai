package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * HeroVerse "Vault" palette.
 *
 * The identity is a cinematic archive: a warm near-black ground, a molten amber
 * primary that reads as marquee/awards rather than sci-fi HUD, a violet
 * secondary for cool contrast, and crimson reserved for destructive or "live"
 * signals only.
 *
 * Per-universe accents are applied on top of this at runtime by
 * [com.example.ui.theme.LocalUniverseAccent], so a Marvel screen and a DC screen
 * feel like different wings of the same building.
 */

// --- Ground and surfaces -----------------------------------------------------
// A slightly warm black. True #000 makes the amber read sickly on OLED.
val BackgroundDark = Color(0xFF08080B)
val SurfaceDark = Color(0xFF101016)
val SurfaceVariantDark = Color(0xFF17171F)
val SurfaceElevated = Color(0xFF21212C)
val SurfaceHighest = Color(0xFF2C2C39)

// --- Accents -----------------------------------------------------------------
val AccentPrimary = Color(0xFFFFB020)      // molten amber - primary actions, active state
val AccentPrimaryDim = Color(0xFFD98A0B)
val AccentViolet = Color(0xFF7C5CFF)       // secondary - counterweight to the amber
val AccentVioletGlow = Color(0xFF9D85FF)
val AccentCrimson = Color(0xFFFF3B4E)      // destructive / live-now only
val AccentGold = Color(0xFFFFD46B)         // ratings and stars
val AccentMint = Color(0xFF3DDC97)         // success / completed

// --- Type --------------------------------------------------------------------
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFA9A9B8)
val TextTertiary = Color(0xFF6C6C7C)
val TextDisabled = Color(0xFF43434F)

// --- Alignment semantics -----------------------------------------------------
val HeroBlue = Color(0xFF4C8DFF)
val VillainRed = Color(0xFFFF4D5E)
val AntiHeroOrange = Color(0xFFFF8A3D)

// --- Universe accents --------------------------------------------------------
val MarvelRed = Color(0xFFE62429)
val DCOrbitBlue = Color(0xFF3B82F6)
val SpiderVersePink = Color(0xFFFF2D8A)
val XMenGold = Color(0xFFF5A524)
val AnimatedDCSky = Color(0xFF38BDF8)
val AnimatedMarvelRose = Color(0xFFF43F5E)
val TheBoysOrange = Color(0xFFFF5A1F)
val InvincibleYellow = Color(0xFFFFD400)

// --- Strokes and glass -------------------------------------------------------
val CardStroke = Color(0x33FFB020)
val CardStrokeSubtle = Color(0x14FFFFFF)
val CardStrokeStrong = Color(0x26FFFFFF)
val GlassWhite5 = Color(0x0DFFFFFF)
val GlassWhite10 = Color(0x1AFFFFFF)
val GlassWhite20 = Color(0x33FFFFFF)
val ScrimBlack = Color(0xCC000000)
