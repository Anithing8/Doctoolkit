package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette — Warm Alabaster Atelier, Deep Prussian Navy & Burnished Copper
val AlabasterCanvasLight = Color(0xFFF8F7F4)
val PureSurfaceLight = Color(0xFFFFFFFF)
val LimestoneTintLight = Color(0xFFF1EFEA)
val HairlineLight = Color(0xFFE6E4DE)
val HairlineStrongLight = Color(0xFFD2CFC6)
val ObsidianInkLight = Color(0xFF14161A)
val GraphiteMutedLight = Color(0xFF5A606B)

val PrussianPrimaryLight = Color(0xFF1E3A5F)
val PrussianDeepLight = Color(0xFF132640)
val SapphireWashLight = Color(0xFFEDF2F8)
val OnPrimaryLight = Color(0xFFFFFFFF)

val CopperAccentLight = Color(0xFFB86B35)
val OnCopperLight = Color(0xFFFFFFFF)
val CopperSoftBgLight = Color(0xFFFDF4EC)
val CopperBadgeBgLight = Color(0xFFFAEBDC)
val CopperBadgeTextLight = Color(0xFF8C4C1F)
val CopperBadgeBorderLight = Color(0xFFECCEB3)

val SuccessLight = Color(0xFF1E6B4B)
val SuccessContainerLight = Color(0xFFEAF5F0)
val ErrorLight = Color(0xFFB42318)
val ErrorContainerLight = Color(0xFFFEF3F2)

// Dark Palette — Midnight Obsidian, Brushed Slate, Ice-Sapphire & Champagne Copper
val ObsidianCanvasDark = Color(0xFF0D0F14)
val CarbonSurfaceDark = Color(0xFF151922)
val SlateTintDark = Color(0xFF1E2330)
val HairlineDark = Color(0xFF252B39)
val HairlineStrongDark = Color(0xFF353D50)
val AlabasterInkDark = Color(0xFFF2F3F6)
val SilverMutedDark = Color(0xFF98A0B2)

val SapphirePrimaryDark = Color(0xFF7FA8E8)
val SapphireWashDark = Color(0xFF1B283D)
val OnPrimaryDark = Color(0xFF091324)

val CopperAccentDark = Color(0xFFD99B66)
val OnCopperDark = Color(0xFF1A1109)
val CopperSoftBgDark = Color(0xFF261E17)
val CopperBadgeBgDark = Color(0xFF322419)
val CopperBadgeTextDark = Color(0xFFF0C39A)
val CopperBadgeBorderDark = Color(0xFF5B402B)

val SuccessDark = Color(0xFF4CC38A)
val SuccessContainerDark = Color(0xFF132C21)
val ErrorDark = Color(0xFFF97066)
val ErrorContainerDark = Color(0xFF3A1616)

@Immutable
data class DocToolkitExtendedColors(
    val accent: Color,
    val onAccent: Color,
    val accentSoftBg: Color,
    val success: Color,
    val successContainer: Color,
    val tabActiveBg: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val badgeBorder: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val spotlightSurface: Color,
    val spotlightOnSurface: Color,
    val spotlightMuted: Color
)

val LightExtendedColors = DocToolkitExtendedColors(
    accent = CopperAccentLight,
    onAccent = OnCopperLight,
    accentSoftBg = CopperSoftBgLight,
    success = SuccessLight,
    successContainer = SuccessContainerLight,
    tabActiveBg = SapphireWashLight,
    borderSubtle = HairlineLight,
    borderStrong = HairlineStrongLight,
    badgeBg = CopperBadgeBgLight,
    badgeText = CopperBadgeTextLight,
    badgeBorder = CopperBadgeBorderLight,
    heroGradientStart = Color(0xFFEEF2F8),
    heroGradientEnd = AlabasterCanvasLight,
    spotlightSurface = Color(0xFF17273E),
    spotlightOnSurface = Color(0xFFF8F7F4),
    spotlightMuted = Color(0xFFB5C4DA)
)

val DarkExtendedColors = DocToolkitExtendedColors(
    accent = CopperAccentDark,
    onAccent = OnCopperDark,
    accentSoftBg = CopperSoftBgDark,
    success = SuccessDark,
    successContainer = SuccessContainerDark,
    tabActiveBg = SapphireWashDark,
    borderSubtle = HairlineDark,
    borderStrong = HairlineStrongDark,
    badgeBg = CopperBadgeBgDark,
    badgeText = CopperBadgeTextDark,
    badgeBorder = CopperBadgeBorderDark,
    heroGradientStart = Color(0xFF151C2B),
    heroGradientEnd = ObsidianCanvasDark,
    spotlightSurface = Color(0xFF1A2233),
    spotlightOnSurface = Color(0xFFF2F3F6),
    spotlightMuted = Color(0xFFA2AEC4)
)

val LocalDocToolkitColors = staticCompositionLocalOf { LightExtendedColors }
