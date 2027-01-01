package com.hosungna.golfscorecard

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * StrokeTally "Masters Emerald Green + Cream" palette with a high-contrast Sunlight mode.
 * Mirrors Palette in golfscorecard-ios-repo/GolfScorecard/Theme.swift.
 */
data class Palette(
    val bg: Color,
    val card: Color,
    val cardDeep: Color,
    val primary: Color,
    val primaryDeep: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val gold: Color,
    val onGold: Color,
    val ink: Color,
    val muted: Color,
    val border: Color,
    val danger: Color,
    val sunlight: Boolean
)

val CreamPalette = Palette(
    bg = Color(0xFFFAF8F3),
    card = Color(0xFFFFFFFF),
    cardDeep = Color(0xFFF1EEE4),
    primary = Color(0xFF0E4B32),
    primaryDeep = Color(0xFF0A3A26),
    primarySoft = Color(0xFFE3EFE6),
    onPrimary = Color(0xFFFFFFFF),
    gold = Color(0xFFB8933B),
    onGold = Color(0xFFFFFFFF),
    ink = Color(0xFF1F2937),
    muted = Color(0xFF6B7280),
    border = Color(0xFFE2DCCD),
    danger = Color(0xFFB3402F),
    sunlight = false
)

val SunlightPalette = Palette(
    bg = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    cardDeep = Color(0xFFEFEFEF),
    primary = Color(0xFF000000),
    primaryDeep = Color(0xFF000000),
    primarySoft = Color(0xFFE8F3EC),
    onPrimary = Color(0xFFFFFFFF),
    gold = Color(0xFF6B4E00),
    onGold = Color(0xFFFFFFFF),
    ink = Color(0xFF000000),
    muted = Color(0xFF1F1F1F),
    border = Color(0xFF000000),
    danger = Color(0xFFA30000),
    sunlight = true
)

fun paletteFor(sunlight: Boolean): Palette = if (sunlight) SunlightPalette else CreamPalette

val LocalPalette = staticCompositionLocalOf { CreamPalette }

@Composable
fun StrokeTallyTheme(sunlight: Boolean, content: @Composable () -> Unit) {
    val p = paletteFor(sunlight)
    val scheme = lightColorScheme(
        primary = p.primary, onPrimary = p.onPrimary, secondary = p.gold, onSecondary = p.onGold,
        background = p.bg, onBackground = p.ink, surface = p.card, onSurface = p.ink,
        surfaceVariant = p.cardDeep, onSurfaceVariant = p.muted, outline = p.border, error = p.danger
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
